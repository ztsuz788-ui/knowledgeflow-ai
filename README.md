# KnowledgeFlow AI

基于 Spring AI 和大语言模型构建的多领域 RAG 知识库问答系统，支持文档上传、文本解析、向量化存储、语义检索、知识增强问答和流式响应。

## 一、项目介绍

KnowledgeFlow AI 是一个面向多领域知识管理与问答场景的 AI 应用系统。

系统通过 RAG（Retrieval-Augmented Generation，检索增强生成）技术，将用户上传的文档转换为向量并存储在 PostgreSQL + pgvector 中。

用户提问时，系统首先检索知识库中的相关内容，再将检索结果与用户问题组合为 Prompt，调用大语言模型生成回答，从而实现基于私有知识库的智能问答。

项目采用前后端分离架构，前端使用 Vue 3，后端使用 Spring Boot 和 Spring AI。

## 二、技术栈

### 后端

- Java 25
- Spring Boot 4
- Spring AI 2
- MyBatis
- Maven
- SSE（Server-Sent Events）

### AI 能力

- 通义千问 Qwen
- Spring AI ChatClient
- Embedding 文本向量化
- RAG 检索增强生成
- Prompt Engineering
- 多轮对话上下文管理

### 数据存储

- PostgreSQL 18
- pgvector
- HNSW 向量索引

### 前端

- Vue 3
- Vite
- Vue Router
- Element Plus
- Axios

## 三、核心功能

### 1. 知识库文档管理

- 支持 PDF、TXT 文档上传。
- 对上传文档进行文本解析。
- 将文档内容切分为多个文本片段（Chunk）。
- 调用 Embedding 模型生成文本向量。
- 将文档向量保存至 PostgreSQL + pgvector。
- 支持文档列表查询与删除。

### 2. RAG 知识问答

系统采用检索增强生成流程：

1. 接收用户问题。
2. 将问题转换为向量。
3. 在 pgvector 中执行语义相似度检索。
4. 获取相关知识片段。
5. 将检索内容注入 Prompt。
6. 调用 Qwen 模型生成回答。
7. 返回回答及相关知识来源。

当知识库中没有足够相关的内容时，系统允许模型结合通用知识回答，而不是强制生成不存在的知识库引用。

### 3. 流式响应

使用 SSE 实现 AI 回答的流式传输。

模型生成内容后，后端持续向前端推送数据，前端逐步展示回答内容，避免等待完整回答生成后才显示。

### 4. 多轮对话

- 支持创建新对话。
- 支持查看历史对话。
- 支持加载历史消息。
- 自动生成对话标题。
- 支持对话切换。
- 自动清理没有消息的空对话。

### 5. 多轮 RAG 检索

在多轮对话场景下，系统结合历史消息对当前问题进行处理，尝试将上下文相关的问题转换为独立问题，再进行知识库检索。

例如：

第一轮：

用户：什么是 Spring Boot？

第二轮：

用户：它和 Spring 有什么区别？

系统会结合上一轮对话理解第二个问题，再进行检索和回答。

## 四、系统架构

```text
                 Vue 3 前端
                     |
                     | HTTP / SSE
                     |
              Spring Boot 后端
                     |
          +----------+----------+
          |                     |
      对话管理               RAG 服务
          |                     |
      MyBatis             问题处理
          |                     |
      PostgreSQL          向量检索
                                |
                         Spring AI
                                |
                    +-----------+-----------+
                    |                       |
                Embedding               Chat Model
                    |                       |
                    +-----------+-----------+
                                |
                         DashScope API
                                |
                       通义千问 Qwen
```

向量数据存储在 PostgreSQL + pgvector 中，通过向量相似度检索获取与用户问题相关的知识片段。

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

确保数据库用户具有相应的建表和数据操作权限。

项目使用 Spring AI PgVectorStore 管理向量存储表。

### 3. 配置环境变量

配置以下环境变量：

```bash
DASHSCOPE_API_KEY=你的API_KEY
DASHSCOPE_BASE_URL=你的DashScope兼容接口地址
```

不要将真实 API Key 提交到 Git 仓库。

### 4. 启动后端

进入后端项目根目录：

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

## 六、项目亮点

1. **完整 RAG 流程：** 实现文档解析、文本分块、Embedding、向量存储、相似度检索和大模型生成的完整链路。
2. **向量数据库：** 使用 PostgreSQL + pgvector 保存文档向量，并采用 HNSW 索引支持向量检索。
3. **Spring AI 集成：** 基于 Spring AI 统一接入大语言模型和 Embedding 模型。
4. **流式输出：** 使用 SSE 实现 AI 回答的实时流式传输。
5. **多轮上下文：** 结合历史对话处理上下文相关问题，提升多轮问答的检索准确性。
6. **前后端分离：** 使用 Vue 3 和 Spring Boot 实现完整的知识库管理与问答交互。

## 七、后续优化方向

- 优化文档 Chunk 切分策略。
- 增加混合检索与 Rerank 重排序。
- 优化检索阈值与 Top-K 参数。
- 增加 Spring AI Tool Calling 工具调用能力。
- 使用 Docker Compose 完成完整部署。
- 增加更完善的异常处理与自动化测试。

## 八、项目定位

KnowledgeFlow AI 是一个基于 Spring AI 的 RAG 知识库问答应用，重点体现大语言模型集成、Embedding 向量化、向量数据库检索、检索增强生成以及前后端流式交互等能力。