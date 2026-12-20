# ChatSkin 聊天皮肤 APP

手机 APP 只负责**展示**聊天界面，AI 通过 **MCP** 往里发消息。拍视频时手机上就像真的在聊天。

内置皮肤：iMessage（浅色 / 深色）、抖音私信、微信、WhatsApp、Telegram。

```
AI（Claude 等，支持 MCP） ──MCP──▶  server（中转站） ◀──每秒刷新──  手机 APP
```

- `android/`：手机 APP（Kotlin + Jetpack Compose）
- `server/`：MCP 中转服务器（Node.js）
- `.github/workflows/build.yml`：推送到 GitHub 后自动打包 APK，发布到 Releases

> 皮肤只是仿照各软件的配色和气泡样式，没有使用任何官方图标或标志。

---

## 第一步：下载 APK

打开仓库的 **Releases**，下载 `ChatSkin.apk`，发到安卓手机安装（需要允许「安装未知来源应用」）。
每次推送代码，Actions 都会自动打包出新的 APK。

如果 Actions 报红，把报错日志发给 Claude，让 TA 帮你改。

## 第二步：部署中转服务器

任选一种免费平台，下面以 Render 为例：

1. 注册 [render.com](https://render.com)，New → **Web Service**，连接你的 GitHub 仓库。
2. 设置：
   - Root Directory：`server`
   - Build Command：`npm install`
   - Start Command：`node index.js`
   - 环境变量：`TOKEN` = 一串你自己编的长密码（只用字母数字，例如 `xiaochar-9f3k2m7q`）
3. 部署完成后得到网址，例如 `https://chatskin-xxxx.onrender.com`。

免费套餐闲置一阵会休眠，第一次访问要等几十秒；聊天记录存在内存里，重启会清空。

本地试跑：

```bash
cd server
npm install
TOKEN=test123 node index.js
```

## 第三步：连接手机和 AI

**手机 APP**：打开后会自动弹设置；之后**长按顶部栏**也能打开。服务器地址填：

```
https://chatskin-xxxx.onrender.com/t/你的TOKEN
```

**AI 这边**：在支持自定义 MCP（远程 / Streamable HTTP）的客户端里添加一个服务器，地址填：

```
https://chatskin-xxxx.onrender.com/t/你的TOKEN/mcp
```

## AI 可以用的工具

| 工具 | 作用 |
| --- | --- |
| `send_message` | 发消息。`from=char` 在左边，`from=me` 在右边；可选 `time` 指定显示时间 |
| `read_my_messages` | 读你在 APP 里输入的新消息 |
| `get_chat_history` | 看最近的聊天记录 |
| `set_contact` | 设置对方的名字 / 状态 / 头像（emoji） |
| `set_skin` | 切换皮肤；`dark=true` 为深色（iMessage 黑白就靠它） |
| `set_typing` | 显示「正在输入」 |
| `clear_chat` | 清空聊天 |

## 拍摄小技巧

- 先让 AI 调用 `set_contact` 和 `set_skin` 布置场景。
- APP 里可以手动覆盖皮肤和明暗（长按顶部栏 → 设置）。
- `time` 参数可以让消息时间显示成你想要的，比如 `21:30`。
