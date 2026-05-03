# 多智能体管理平台

> 基于 Spring AI Alibaba + ReactAgent 的企业级多智能体协作平台

## 📋 目录

- [项目简介](#项目简介)
- [核心特性](#核心特性)
- [技术架构](#技术架构)
- [快速开始](#快速开始)
- [功能预览](#功能预览)
- [项目结构](#项目结构)
- [配置说明](#配置说明)
- [开发文档](#开发文档)
- [常见问题](#常见问题)
- [许可证](#许可证)

## 项目简介

多智能体管理平台是一个企业级的 AI Agent 协作平台，旨在统一管理智能体生命周期、工具、MCP 配置与工作空间，支持多智能体路由、串行、并行、主管四种协同模式，基于 ReactAgent 实现推理-行动闭环，默认对接火山引擎 CodingPlan、小米 CodingPlan 两大订阅方案。

### 核心价值

- 🚀 **降低多智能体开发与运维成本**
- 📊 **提升复杂任务拆解与执行效率**
- 🧩 **实现能力模块化、可复用、可扩展**
- 🔍 **全流程可观测、可审计、可回溯**
- 🔗 **无缝对接主流 AI 编程订阅方案，内置工具开箱即用**

## 核心特性

### 🏗️ 四大核心模块

| 模块 | 功能描述 |
|------|---------|
| **智能体管理** | Agent 生命周期管理、工具绑定、模型配置、在线调试 |
| **工具管理** | 内置工具（浏览器自动化、图片生成）+ 自定义工具（HTTP/函数/脚本） |
| **模型 管理** | 统一模型配置中心，管理火山引擎/小米 CodingPlan |
| **工作空间管理** | 多智能体协同编排，支持四种协同模式 |

### 🤖 四种协同模式

1. **路由模式 (Routing)**: 按意图分发至不同智能体
2. **串行模式 (Sequential)**: 按固定顺序依次执行
3. **并行模式 (Parallel)**: 多智能体同时执行后汇总
4. **主管模式 (Supervisor)**: 统一调度子智能体

### 🎯 其他特性

- ✅ 基于 Spring AI Alibaba ReactAgent 框架
- ✅ 支持 SSE 流式输出与工具调用可视化
- ✅ HITL 人工在环（Human In The Loop）
- ✅ Skills 技能商店与热加载
- ✅ 内置浏览器自动化工具（Playwright）
- ✅ 内置图片生成工具（火山引擎）
- ✅ 完整的日志审计与执行历史
- ✅ Vue3 + Ant Design X Hybrid UI

## 技术架构

### 后端技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 3.5.3 | 核心框架 |
| Spring AI Alibaba | 1.1.2.0 | AI Agent 框架 |
| Spring AI | 1.1.2 | AI 模型集成 |
| Spring Data JPA | - | ORM 框架 |
| H2 Database | - | 开发环境数据库 |
| Playwright | 1.49.0 | 浏览器自动化 |
| Hutool | 5.8.28 | 工具类库 |
| Knife4j | 4.5.0 | API 文档 |

### 前端技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.5.13 | 前端框架 |
| Ant Design Vue | 4.2.6 | UI 组件库 |
| Ant Design X | 1.0.0 | AI 应用组件库 |
| Vue Router | 4.5.0 | 路由管理 |
| Pinia | 2.3.0 | 状态管理 |
| Axios | 1.7.9 | HTTP 客户端 |
| Vite | 6.0.5 | 构建工具 |

## 快速开始

### 环境要求

- **Java**: 17+
- **Node.js**: 18+
- **Maven**: 3.8+
- **npm** 或 **pnpm**: 最新版本

### 1. 克隆项目

```bash
git clone <repository-url>
cd p000_llm_multi_agent_java
```

### 2. 配置环境变量

复制 `backend_v2/src/main/resources/application.yml` 中的配置，并设置以下环境变量：

```bash
# 小米 CodingPlan 配置
export XIAOMI_API_KEY="your-xiaomi-api-key"
export XIAOMI_BASE_URL="https://token-plan-cn.xiaomimimo.com"
export XIAOMI_MODEL="mimo-v2.5-pro"

# 火山引擎图片生成配置
export VOLCENGINE_API_KEY="your-volcengine-api-key"
```

### 3. 启动后端服务

```bash
cd backend_v2
mvn clean install
mvn spring-boot:run
```

后端服务将在 `http://localhost:8080/api` 启动

- Swagger UI: `http://localhost:8080/api/swagger-ui.html`
- H2 Console: `http://localhost:8080/api/h2-console`

### 4. 启动前端服务

```bash
cd frontend
npm install
npm run dev
```

前端服务将在 `http://localhost:5173` 启动

### 5. Playwright 浏览器安装（首次运行）

如果需要使用浏览器自动化工具，需要安装 Playwright 浏览器：

```bash
cd backend_v2
mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"
```

## 功能预览

### 1. 首页仪表盘

![首页](docs/img/1-首页.png)

平台首页展示智能体、工具、工作空间的统计概览，以及最近执行历史和系统状态。

### 2. 智能体管理

![智能体管理](docs/img/2-智能体管理.png)

- 创建/编辑智能体
- 配置模型参数（温度、最大 Token 等）
- 绑定工具与技能
- 设置系统提示词与角色人设

### 3. 智能体测试

![智能体测试](docs/img/3-智能体测试.png)

- 在线调试智能体
- 实时流式输出
- 可视化工具调用过程
- 完整的思考链与执行日志

### 4. 工作空间创建

![工作空间创建](docs/img/4-工作空间创建.png)

- 配置多智能体协同
- 选择协同模式（路由/串行/并行/主管）
- 设置调度规则与输出格式

### 5. 工作空间运行

![工作空间运行](docs/img/5-工作空间运行.png)

- 执行多智能体协同任务
- 实时监控执行过程
- 查看完整执行链路
- 导出结果与报告

## 项目结构

```
p000_llm_multi_agent_java/
├── backend/                    # 旧版本后端（已废弃）
├── backend_v2/                 # 新版本后端（当前使用）
│   ├── src/main/java/com/multiagent/v2/
│   │   ├── common/             # 公共模块（异常、返回结果）
│   │   ├── config/             # 配置类
│   │   │   ├── agent/          # Agent 工厂与模板
│   │   │   ├── hook/           # SSE 与日志 Hook
│   │   │   ├── interceptor/    # 工具调用拦截器
│   │   │   └── tool/           # 工具模板
│   │   ├── controller/         # API 控制器
│   │   ├── dto/                # 数据传输对象
│   │   ├── entity/             # JPA 实体
│   │   ├── repository/         # 数据访问层
│   │   └── service/            # 业务逻辑层
│   └── src/main/resources/
│       ├── application.yml     # 应用配置
│       └── skills/             # 内置技能
├── frontend/                   # 前端项目
│   ├── src/
│   │   ├── api/                # API 接口
│   │   ├── components/         # 组件
│   │   ├── layouts/            # 布局
│   │   ├── router/             # 路由
│   │   └── views/              # 页面视图
│   └── package.json
├── data/                       # H2 数据库文件
├── docs/                       # 文档
│   ├── img/                    # 截图
│   └── 工程问题全记录.md       # 工程问题记录
└── 多智能体管理平台 PRD 文档.md  # 产品需求文档
```

## 配置说明

### 后端配置 (application.yml)

```yaml
server:
  port: 8080                          # 服务端口
  servlet:
    context-path: /api                # 上下文路径

spring:
  datasource:
    url: jdbc:h2:file:./data/multiagent_v2;AUTO_SERVER=TRUE
  jpa:
    hibernate:
      ddl-auto: update               # 自动更新表结构
  ai:
    openai:
      api-key: ${XIAOMI_API_KEY:sk-placeholder}
      base-url: ${XIAOMI_BASE_URL:https://token-plan-cn.xiaomimimo.com}
      chat:
        options:
          model: ${XIAOMI_MODEL:mimo-v2.5-pro}
          temperature: 0.7
          max-tokens: 40960

volcengine:
  image:
    api-key: ${VOLCENGINE_API_KEY:}
    base-url: https://ark.cn-beijing.volces.com/api/v3/images/generations
    default-model: doubao-seedream-4-5-251128

skills:
  enabled: true
  auto-reload: true                   # 技能自动重载（开发环境）
```

### 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| XIAOMI_API_KEY | 小米 CodingPlan API Key | - |
| XIAOMI_BASE_URL | 小米 CodingPlan Base URL | `https://token-plan-cn.xiaomimimo.com` |
| XIAOMI_MODEL | 小米 CodingPlan 模型 | `mimo-v2.5-pro` |
| VOLCENGINE_API_KEY | 火山引擎 API Key | - |

## 开发文档

### 工程问题记录

项目开发过程中遇到的所有问题与解决方案，请参考：

- [工程问题全记录.md](docs/工程问题全记录.md)

### 产品需求文档

- [多智能体管理平台 PRD 文档.md](多智能体管理平台%20PRD%20文档.md)

### 内置工具列表

| 工具名称 | 类型 | 描述 |
|----------|------|------|
| Browser Automation | 内置 | 浏览器自动化、UI 测试 |
| Image Generation | 内置 | 火山引擎图片生成 |
| Web Search | 内置 | 网络搜索（占位实现） |
| File Operations | 内置 | 文件读写、目录操作 |
| Terminal | 内置 | 终端命令执行 |
| Preview | 内置 | 网页预览 |

### API 文档

后端启动后访问：`http://localhost:8080/api/swagger-ui.html`

## 常见问题

### Q: Playwright 浏览器安装失败怎么办？

A: 请确保网络连接正常，可以尝试使用国内镜像：

```bash
PLAYWRIGHT_DOWNLOAD_HOST=https://npmmirror.com/mirrors/playwright/ \
mvn exec:java -e -D exec.mainClass=com.microsoft.playwright.CLI -D exec.args="install chromium"
```

### Q: maxTokens 设置多少合适？

A: 建议根据不同任务类型设置：
- 简单对话: 1024-2048
- 普通任务: 2048-4096
- 复杂任务/工具调用: 4096-8192

详细说明请参考 [工程问题全记录.md](docs/工程问题全记录.md)

### Q: H2 数据库文件被锁定无法删除？

A: 请确保后端服务已完全停止后再删除 `data/` 目录下的文件。

### Q: 如何切换到 MySQL 数据库？

A: 修改 `application.yml` 中的 `datasource` 配置，并添加 MySQL 驱动依赖即可。

## 许可证

Copyright © 2026 多智能体管理平台项目组

---

**注意**: 这是一个开源演示项目，用于学习和研究 Spring AI Alibaba 框架。
