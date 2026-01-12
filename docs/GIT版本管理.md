# Git 版本管理（从 0 开始）

本文件说明两件事：
- **如何创建 Git 仓库**（初始化、首提交、关联远端）
- **如何创建“版本”**（推荐用 tag：`v1.2.3`）

## 1) 初始化 Git 仓库（第一次）

在项目根目录执行：

```bash
git init
git add .
git commit -m "chore: initial import"
```

> 建议先确认根目录已有 `.gitignore`，避免把 `build/`、`.gradle/`、`local.properties`、`*.jks` 等误提交。

### 关联远端仓库（例如 GitHub/GitLab）

```bash
git remote add origin <你的远端仓库地址>
git branch -M main
git push -u origin main
```

## 2) 日常分支策略（推荐一个简单可落地的）

- **main**：稳定分支（随时可打版本）
- **dev**：日常集成分支
- **feature/***：功能分支（从 dev 拉出）
- **fix/***：修复分支（从 dev 或 main 拉出，视情况）

示例：

```bash
git checkout -b dev
git push -u origin dev

git checkout -b feature/login-fix dev
...修改代码...
git add .
git commit -m "fix(login): handle token expired"
git push -u origin feature/login-fix
```

## 3) “Git 版本”怎么创建？（用 tag）

### 3.1 语义化版本（SemVer）建议

推荐格式：`vMAJOR.MINOR.PATCH`
- **MAJOR**：不兼容改动
- **MINOR**：向后兼容的新功能
- **PATCH**：向后兼容的 bug 修复

### 3.2 打 tag（本地）

```bash
git tag -a v1.0.0 -m "release: v1.0.0"
```

### 3.3 推送 tag 到远端

```bash
git push origin v1.0.0
```

> 之后在 GitHub/GitLab 上可以基于该 tag 创建 Release，并填写发布说明。

### 3.4 查看已有版本

```bash
git tag --list
git show v1.0.0
```

## 4) 发版前的最小检查清单（建议写进团队习惯）

- **确认本地私密文件未提交**：`local.properties`、`*.jks`、账号密钥等
- **确认变更已记录**：更新 `docs/开发记录.md`
- **确认 tag 对应 commit**：tag 打在你想发布的 commit 上

## 5) 本项目远端仓库信息（cnapp）

> 目的：以后换电脑/重装环境，照这里复制即可快速恢复远端配置。

- **SSH**：`git@github.com:dapao188188/cnapp.git`
- **HTTPS**：`https://github.com/dapao188188/cnapp.git`

### 5.1 首次绑定 origin 并推送（含 tags）

在项目根目录执行：

```bash
git remote add origin git@github.com:dapao188188/cnapp.git
git push -u origin main
git push origin --tags
```

> 若你没有配置 SSH Key，也可以把第一行换成 HTTPS 地址：
> `git remote add origin https://github.com/dapao188188/cnapp.git`

### 5.2 HTTPS 推送（推荐：不折腾 SSH key）

GitHub 现在 HTTPS 推送通常需要 **Personal Access Token (PAT)**（相当于“密码”）。

> 安全提示：
> - **不要把 PAT 写入任何仓库文件/文档**，也不要提交到 Git。
> - 不要把 PAT 发到聊天记录/截图里；一旦泄露，立刻在 GitHub 里 **删除该 token 并重新生成**。

```bash
git remote set-url origin https://github.com/dapao188188/cnapp.git
git push -u origin main
git push origin --tags
```

当 Git 提示输入账号密码时：
- **Username**：你的 GitHub 用户名（如 `dapao188188`）
- **Password**：粘贴你的 **PAT**（不是 GitHub 登录密码）

### 5.2.1 一键自动推送脚本（推荐）

仓库内提供脚本：`scripts/push_github_https.sh`

- **安全原则**：脚本可提交；**token 不进仓库**，只通过环境变量/本地文件注入。
- **默认远端**：`https://github.com/dapao188188/cnapp.git`

#### 方案 A：最简单（手工输入 PAT）

```bash
./scripts/push_github_https.sh
```

按提示输入：
- Username：GitHub 用户名
- Password：PAT

#### 方案 B：自动（从环境变量读取，不交互）

```bash
export GITHUB_USER="dapao188188"
export GITHUB_TOKEN="你的PAT"
./scripts/push_github_https.sh
```

> 提醒：别把 `export ...TOKEN...` 写进仓库脚本/文档；只在你自己机器的 shell 配置或密码管理器里保存。

#### 方案 C：用本地 env 文件（不提交）

把 `config/github.env.example` 复制为 `config/github.env`，填入你自己的 token，然后：

```bash
set -a
source config/github.env
set +a
./scripts/push_github_https.sh
```

#### 建议：用系统凭据管理器保存（避免每次都输）

Linux 常见做法之一是启用 git credential helper（不同发行版/桌面环境略有差异）。
你也可以选择最简单的“缓存一段时间”：

```bash
git config --global credential.helper 'cache --timeout=28800'
```

> 说明：上面会缓存 8 小时；若你不想全局生效，去掉 `--global` 在仓库内配置即可。

### 5.3 SSH key 在哪里？怎么生成？

#### SSH key 默认位置（Linux）
- 私钥：`~/.ssh/id_ed25519` 或 `~/.ssh/id_rsa`
- 公钥：`~/.ssh/id_ed25519.pub` 或 `~/.ssh/id_rsa.pub`

#### 生成一对 key（推荐 ed25519）

```bash
ssh-keygen -t ed25519 -C "rjedh77@gmail.com"
```

把公钥内容（`~/.ssh/id_ed25519.pub`）复制到 GitHub：
`Settings -> SSH and GPG keys -> New SSH key`


