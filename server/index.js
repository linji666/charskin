import express from 'express';
import { McpServer } from '@modelcontextprotocol/sdk/server/mcp.js';
import { StreamableHTTPServerTransport } from '@modelcontextprotocol/sdk/server/streamableHttp.js';
import { z } from 'zod';

const TOKEN = process.env.TOKEN || 'change-me';
const PORT = process.env.PORT || 3000;
const SKINS = ['imessage', 'douyin', 'wechat', 'whatsapp', 'telegram', 'instagram'];
const MAX_MESSAGES = 500;

// ---------- 聊天状态（存在内存里，服务器重启会清空） ----------
const state = {
  messages: [],
  nextId: 1,
  lastReadId: 0, // 「我」发的消息，AI 已读到哪一条
  // 留空表示用 APP 里各皮肤的默认值（iMessage 默认显示号码）
  contact: { name: '', status: '', avatar: '' },
  skin: 'imessage',
  dark: false,
  typing: false,
};

const nowStr = () =>
  new Date().toLocaleTimeString('zh-CN', {
    timeZone: process.env.TZ_NAME || 'Asia/Shanghai',
    hour12: false,
    hour: '2-digit',
    minute: '2-digit',
  });

function push(from, text, time) {
  state.messages.push({ id: state.nextId++, from, text, time: time || nowStr() });
  if (state.messages.length > MAX_MESSAGES) state.messages.shift();
  if (from === 'char') state.typing = false;
}

const ok = (text) => ({ content: [{ type: 'text', text }] });

// ---------- MCP 工具（每次请求新建一个 server，无状态） ----------
function buildServer() {
  const s = new McpServer({ name: 'chatskin', version: '1.1.0' });

  s.tool(
    'send_message',
    '往手机聊天界面发一条消息。from=char 表示 TA（左边气泡），from=me 表示「我」（右边气泡）。time 可选，格式 HH:mm，用来拍摄时指定显示的时间。',
    {
      text: z.string().min(1).describe('消息内容'),
      from: z.enum(['char', 'me']).default('char').describe('谁发的，默认 char'),
      time: z.string().optional().describe('显示的时间，例如 21:30'),
    },
    async ({ text, from, time }) => {
      push(from ?? 'char', text, time);
      return ok(`已发送（${from ?? 'char'}）：${text}`);
    }
  );

  s.tool(
    'read_my_messages',
    '读取手机上「我」在 APP 里新发的、还没读过的消息。读完会标记为已读。',
    {},
    async () => {
      const fresh = state.messages.filter((m) => m.from === 'me' && m.id > state.lastReadId);
      state.lastReadId = state.nextId - 1;
      if (!fresh.length) return ok('没有新消息');
      return ok(fresh.map((m) => `[${m.time}] ${m.text}`).join('\n'));
    }
  );

  s.tool(
    'get_chat_history',
    '查看最近的聊天记录。',
    { limit: z.number().int().min(1).max(100).default(20) },
    async ({ limit }) => {
      const list = state.messages.slice(-(limit ?? 20));
      if (!list.length) return ok('聊天记录是空的');
      const who = state.contact.name || '对方';
      return ok(list.map((m) => `[${m.time}] ${m.from === 'me' ? '我' : who}: ${m.text}`).join('\n'));
    }
  );

  s.tool(
    'set_contact',
    '设置聊天界面顶部显示的对方信息：名字、状态（如「在线」「活跃中」）、头像（一个 emoji 或一个字）。不设置时 APP 用各皮肤默认值；手机上本地改过的名称和头像优先。',
    {
      name: z.string().optional(),
      status: z.string().optional(),
      avatar: z.string().optional(),
    },
    async ({ name, status, avatar }) => {
      if (name !== undefined) state.contact.name = name;
      if (status !== undefined) state.contact.status = status;
      if (avatar !== undefined) state.contact.avatar = avatar;
      return ok(`联系人已更新：${JSON.stringify(state.contact)}`);
    }
  );

  s.tool(
    'set_skin',
    `切换聊天软件皮肤：${SKINS.join(' / ')}。dark=true 为深色，false 为浅色（iMessage 黑白两版就靠这个）。注意：手机上手动选过皮肤的话，需要在 APP 设置里改回「跟随 AI」才会生效。`,
    {
      skin: z.enum(['imessage', 'douyin', 'wechat', 'whatsapp', 'telegram', 'instagram']),
      dark: z.boolean().optional(),
    },
    async ({ skin, dark }) => {
      state.skin = skin;
      if (dark !== undefined) state.dark = dark;
      return ok(`皮肤：${state.skin}，${state.dark ? '深色' : '浅色'}`);
    }
  );

  s.tool(
    'set_typing',
    '显示或隐藏「对方正在输入」的小气泡。发出 char 的消息后会自动关闭。',
    { typing: z.boolean() },
    async ({ typing }) => {
      state.typing = typing;
      return ok(typing ? '正在输入…' : '已取消');
    }
  );

  s.tool('clear_chat', '清空聊天记录。', {}, async () => {
    state.messages = [];
    state.lastReadId = state.nextId - 1;
    state.typing = false;
    return ok('已清空');
  });

  return s;
}

// ---------- HTTP ----------
const app = express();
app.use(express.json({ limit: '1mb' }));

app.get('/', (_req, res) => res.send('chatskin server is running'));

// 路径里带 token：/t/<TOKEN>/...
app.use('/t/:token', (req, res, next) => {
  if (req.params.token !== TOKEN) return res.status(401).json({ error: 'bad token' });
  next();
});

// 给手机 APP 轮询用
app.get('/t/:token/api/state', (_req, res) => {
  res.json({
    messages: state.messages,
    contact: state.contact,
    skin: state.skin,
    dark: state.dark,
    typing: state.typing,
  });
});

// 手机 APP 里「我」输入的消息
app.post('/t/:token/api/send', (req, res) => {
  const text = String(req.body?.text ?? '').trim();
  if (!text) return res.status(400).json({ error: 'empty' });
  push('me', text);
  res.json({ ok: true });
});

// MCP 入口（Streamable HTTP，无状态）
app.post('/t/:token/mcp', async (req, res) => {
  const server = buildServer();
  const transport = new StreamableHTTPServerTransport({ sessionIdGenerator: undefined });
  res.on('close', () => {
    transport.close();
    server.close();
  });
  try {
    await server.connect(transport);
    await transport.handleRequest(req, res, req.body);
  } catch (e) {
    console.error(e);
    if (!res.headersSent) {
      res.status(500).json({ jsonrpc: '2.0', error: { code: -32603, message: 'Internal error' }, id: null });
    }
  }
});

const notAllowed = (_req, res) =>
  res.status(405).json({ jsonrpc: '2.0', error: { code: -32000, message: 'Method not allowed.' }, id: null });
app.get('/t/:token/mcp', notAllowed);
app.delete('/t/:token/mcp', notAllowed);

app.listen(PORT, () => {
  console.log(`chatskin server on :${PORT}`);
  if (TOKEN === 'change-me') console.warn('警告：请设置环境变量 TOKEN，不要用默认值！');
});
