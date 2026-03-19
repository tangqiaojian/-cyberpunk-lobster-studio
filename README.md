# 图片转 Word / PDF Demo

这是一个首版原型项目：

- 前端：Vue 3 + Vite
- 后端：Java 17 + Spring Boot
- 数据库：PostgreSQL（支持保存最近转换记录）

## 当前能力

1. 上传 PNG / JPG / WEBP 图片
2. 后端生成一个带基础样式的 `.docx`
3. 后端生成一个带基础样式的 `.pdf`
4. 两个文件打包成 ZIP 返回给前端下载
5. 转换记录可写入 PostgreSQL，并在前端显示最近历史（数据库不可用时自动降级为空列表）

> 当前版本优先完成“能跑通的第一版”，还没有加入 OCR、版面分析、历史任务存储等完整业务能力。

## 目录结构

```bash
.
├── backend          # Spring Boot 后端
├── frontend         # Vue 3 前端
├── docker-compose.yml
└── .env.example
```

## 推荐启动方式（Docker Compose）

如果你的机器可以访问 Docker Hub / Maven / npm，这是目前最省事的启动方式：

```bash
docker compose up --build
```

启动后默认地址：

- 前端：`http://localhost:5173`
- 后端健康检查：`http://localhost:8080/api/conversions/health`
- 后端历史记录：`http://localhost:8080/api/conversions/history`

容器说明：

- `postgres`：PostgreSQL 16
- `backend`：Spring Boot API 服务
- `frontend`：Nginx 托管的 Vue 构建产物

## 本地开发启动方式

### 1) 启动后端

```bash
cd backend
mvn spring-boot:run
```

默认端口：`8080`

可选数据库环境变量：

```bash
export DB_URL=jdbc:postgresql://localhost:5432/lobster_studio
export DB_USERNAME=postgres
export DB_PASSWORD=postgres
export CORS_ALLOWED_ORIGIN=http://localhost:5173
```

### 2) 启动前端

```bash
cd frontend
npm install
npm run dev
```

默认端口：`5173`

## 环境变量

也可以把 `.env.example` 复制成 `.env`，统一管理本地配置：

```bash
cp .env.example .env
```

当前提供的变量：

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `CORS_ALLOWED_ORIGIN`
- `SERVER_PORT`

## 后续建议

- 接入 OCR（如 PaddleOCR / Tesseract / 商业 OCR API）
- 将识别出的标题、正文、表格写入 Word
- 丰富转换记录表，增加用户、状态、耗时、文件存储路径等字段
- 增加用户登录、批量转换、模板主题等功能
