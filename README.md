# KnowledgeFlow AI

基于 Spring AI 和大语言模型构建的多领域 RAG 知识库问答系统，支持 PDF/TXT 文档上传、文本解析、向量化存储、语义检索、知识增强问答、SSE 流式响应、多轮对话及 Agent Tool Calling。

项目采用前后端分离架构，结合 PostgreSQL + pgvector 实现知识库向量存储，并通过 JWT 实现用户身份认证与数据隔离。

## 一、项目介绍

KnowledgeFlow AI 是一个面向多领域知识管理与问答场景的 AI 应用系统。

系统通过 RAG（Retrieval-Augmented Generation，检索增强生成）技术，将用户上传的文档解析为文本片段，调用 Embedding 模型生成向量，并存储在 PostgreSQL + pgvector 中。

用户提问时，系统首先将问题转换为向量，在知识库中检索相关内容，再将检索结果与用户问题组合为 Prompt，调用大语言模型生成回答，实现基于私有知识库的智能问答。

此外，系统集成轻量级 Agent Tool Calling 能力，允许大语言模型根据用户问题自主选择调用知识库统计、文档列表查询等工具。

项目采用前后端分离架构：
- 后端：Spring Boot、Spring AI、MyBatis。
- 前端：Vue 3、Vite、Element Plus。
- 数据库：PostgreSQL、pgvector。
- 大模型：通义千问 Qwen。

## 二、技术栈

### 后端
- Java 25
- Spring Boot 4.1.3
- Spring AI 2.0.3
- MyBatis
- Maven
- Spring Security
- JWT（JJWT）
- SSE（Server-Sent Events）

### AI 能力
- 通义千问 Qwen
- Spring AI ChatClient
- Embedding 文本向量化
- RAG 检索增强生成
- Prompt Engineering
- 多轮对话上下文管理
- Agent Tool Calling

### 数据存储
- PostgreSQL 18
- pgvector
- HNSW 向量索引

### 前端
- Vue 3
- Vite
- Vue Router
- Element Plus
- Fetch API

### 部署与运维
- Docker
- Docker Compose
- Nginx
- Linux ECS

## 三、核心功能

### 1. 用户认证与数据隔离

- 支持用户注册与登录。
- 使用 BCrypt 对用户密码进行加密存储。
- 使用 JWT 实现无状态身份认证。
- 通过 Spring Security 和自定义 JWT Filter 实现接口鉴权。
- 基于当前登录用户 ID 对文档、对话、消息及向量检索进行数据隔离。

不同用户只能访问自己的知识库文档和对话记录。

### 2. 知识库文档管理

- 支持 PDF、TXT 文档上传。
- 使用 PDFBox 提取 PDF 文本。
- 对文档内容进行文本解析和分块（Chunk）。
- 调用 Embedding 模型生成文本向量。
- 将文档向量保存至 PostgreSQL + pgvector。
- 支持文档列表查询、处理和删除。
- 支持查看文档分块内容。

说明：当前 PDF 解析基于文本提取，支持包含可提取文字的 PDF，暂不支持纯图片扫描件的 OCR 识别。

### 3. RAG 知识问答

系统采用检索增强生成流程：

1. 接收用户问题。
2. 将问题转换为向量。
3. 在 pgvector 中执行语义相似度检索。
4. 获取相关知识片段。
5. 将检索内容注入 Prompt。
6. 调用 Qwen 模型生成回答。
7. 返回回答及相关知识来源。

系统通过向量检索获取与用户问题相关的知识内容，并结合大语言模型生成自然语言回答。

当知识库中没有足够相关的内容时，系统允许模型结合通用知识回答，而不是强制生成不存在的知识库引用。

### 4. SSE 流式响应

使用 SSE（Server-Sent Events）实现 AI 回答的流式传输。

模型生成内容后，后端持续向前端推送数据，前端逐步展示回答内容，避免等待完整回答生成后才显示。

### 5. 多轮对话管理

- 支持创建新对话。
- 支持查看历史对话。
- 支持加载历史消息。
- 自动生成对话标题。
- 支持对话切换。
- 支持删除对话。
- 自动清理没有消息的空对话。

### 6. 多轮 RAG 检索

在多轮对话场景下，系统结合历史消息处理当前问题，尝试将上下文相关的问题转换为独立问题，再进行知识库检索。

例如：

第一轮：

用户：什么是 Spring Boot？

第二轮：

用户：它和 Spring 有什么区别？

系统会结合上一轮对话理解第二个问题，再进行检索和回答，提升多轮问答场景下的检索准确性。

### 7. Agent Tool Calling

基于 Spring AI Tool Calling 实现轻量级 Agent 工具调用能力。

目前提供两个只读工具：

- 文档数量统计：查询当前用户知识库中的文档数量。
- 文档信息查询：获取当前用户的文档列表及相关信息。

大语言模型根据用户问题判断是否需要调用工具，并将工具执行结果整合到最终回答中。

通过工具调用，使系统不仅能够检索文档内容，还能够主动查询和利用知识库中的结构化信息。

## 四、系统架构

```text
                    Vue 3 前端
                        |
                    HTTP / SSE
                        |
                 Spring Boot 后端
                        |
        +---------------+----------------+
        |               |                |
     用户认证         对话管理          知识库管理
        |               |                |
   Spring Security    MyBatis          MyBatis
        |               |                |
       JWT          PostgreSQL       PostgreSQL
                                         |
                                    文档解析
                                         |
                                    文本分块
                                         |
                                    Embedding
                                         |
                                    pgvector
                                         |
                                    向量检索
                                         |
                                    RAG 服务
                                         |
                              +----------+----------+
                              |                     |
                          ChatClient           Tool Calling
                              |                     |
                              +----------+----------+
                                         |
                                    DashScope API
                                         |
                                   Qwen 大模型
```

核心数据处理流程：

```text
PDF / TXT 文档
      |
      v
   文本解析
      |
      v
   文本分块
      |
      v
  Embedding 模型
      |
      v
 PostgreSQL + pgvector
      |
      v
   向量检索
      |
      v
   RAG Prompt
      |
      v
  Qwen Chat Model
      |
      v
   SSE 流式输出
      |
      v
    Vue 3 前端
```

## 五、项目运行

### 1. 环境要求

- JDK 25
- Maven 3.9+
- Node.js
- PostgreSQL 18
- pgvector 扩展
- DashScope API Key

### 2. 数据库准备

创建数据库：

```sql
CREATE DATABASE knowledgeflow_ai;
```

连接数据库后启用 pgvector：

```sql
CREATE EXTENSION IF NOT EXISTS vector;
```

项目使用 Spring AI PgVectorStore 管理向量存储表。

首次运行时，需要确保数据库用户具有相应的建表和数据操作权限。

此外，项目需要创建用户、文档、对话、消息等业务数据表。相关表结构及初始化 SQL 以项目实际数据库迁移脚本为准。

### 3. 配置环境变量

后端需要配置以下环境变量：

```bash
DASHSCOPE_API_KEY=你的API_KEY
DASHSCOPE_BASE_URL=你的DashScope兼容接口地址

JWT_SECRET=你的JWT签名密钥
```

数据库连接信息根据本地 PostgreSQL 环境配置。

不要将真实 API Key、JWT 密钥或数据库密码提交到 Git 仓库。

### 4. 启动后端

进入项目根目录：

```bash
mvn spring-boot:run
```

后端默认运行在：

```text
http://localhost:8080
```

### 5. 启动前端

进入前端目录：

```bash
cd frontend
```

安装依赖：

```bash
npm install
```

启动开发服务器：

```bash
npm run dev
```

根据 Vite 输出的地址访问前端页面。

### 6. Docker Compose 部署

项目支持通过 Docker Compose 部署前端、后端和 PostgreSQL。

配置 `.env` 文件，填写数据库、JWT 和 DashScope 相关环境变量。

启动服务：

```bash
docker compose up -d --build
```

查看容器状态：

```bash
docker compose ps
```

查看后端日志：

```bash
docker compose logs -f backend
```

查看前端日志：

```bash
docker compose logs -f frontend
```

当前部署配置中，前端通过 Nginx 提供静态页面服务，并将 API 请求转发至 Spring Boot 后端。

PostgreSQL 数据通过 Docker Volume 持久化，上传文档通过宿主机目录挂载进行持久化。

## 六、项目亮点

1. **完整 RAG 流程：** 实现文档解析、文本分块、Embedding、向量存储、相似度检索和大模型生成的完整链路。
2. **向量数据库：** 使用 PostgreSQL + pgvector 保存文档向量，并采用 HNSW 索引支持向量检索。
3. **Spring AI 集成：** 基于 Spring AI 接入大语言模型和 Embedding 模型，完成 RAG 与 Agent 工具调用。
4. **Agent Tool Calling：** 实现文档数量统计和文档信息查询工具，使大模型能够根据用户问题自主选择工具。
5. **流式输出：** 使用 SSE 实现 AI 回答的实时流式传输。
6. **多轮上下文：** 结合历史对话处理上下文相关问题，改善多轮问答场景下的检索效果。
7. **用户数据隔离：** 使用 JWT 和 Spring Security 实现身份认证，并在业务查询及向量检索中加入用户维度过滤。
8. **前后端分离：** 使用 Vue 3 和 Spring Boot 实现完整的知识库管理与问答交互。
9. **容器化部署：** 使用 Docker Compose 部署前后端及 PostgreSQL，支持数据库和上传文件持久化。

## 七、后续优化方向

- 增加扫描件 PDF 的 OCR 识别能力。
- 优化文档 Chunk 切分策略。
- 增加混合检索与 Rerank 重排序。
- 优化向量检索阈值与 Top-K 参数。
- 扩展 Agent 工具类型及工具调用场景。
- 增加更完善的异常处理与自动化测试。
- 完善 HTTPS、日志监控及生产环境安全配置。

## 八、项目定位

KnowledgeFlow AI 是一个基于 Spring AI 的多领域 RAG 知识库问答应用。

项目重点体现 Java 后端开发、大语言模型集成、Embedding 向量化、向量数据库检索、RAG 检索增强生成、Agent Tool Calling、SSE 流式交互、JWT 身份认证及 Docker 容器化部署等能力。