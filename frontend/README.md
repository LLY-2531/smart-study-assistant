# 前端 · 智能学习辅助系统

Vue 3 + Vite 3 + Element Plus + ECharts 5。

## 启动

```bash
npm install
npm run dev      # http://localhost:5173
```

后端需要先跑在 `http://localhost:8085`，`vite.config.js` 里 `/api` 和 `/files` 都代理到它。换端口时两处一起改。

## 目录

```
src/
├── api/            # 接口封装，按模块拆分（study.js / emp.js / dept.js ...）
├── router/         # 路由表 + 管理员守卫（ADMIN_ONLY）
├── utils/
│   ├── request.js  # Axios 实例：注入 token、统一错误提示、401 跳登录
│   └── format.js   # 时间格式化
├── views/
│   ├── layout/     # 侧边栏 + 顶栏，菜单按 role 渲染
│   ├── index/      # 学习仪表盘
│   ├── study/      # ai / chat / task / checkin / diary / profile
│   ├── emp/ dept/ log/   # 管理端页面
│   ├── report/     # ECharts 统计
│   └── login/ register/
└── assets/
```

## 约定

- 所有请求走 `/api` 前缀，由 Vite 代理转发，不在代码里写后端地址
- `request.js` 拦截器统一处理：携带 `Authorization: Bearer`、`code != 200` 弹错误、401 清登录态回登录页
- 权限三层：菜单 `v-if` 隐藏 → 路由守卫拦截 → 后端拦截器兜底（403）
- 学习任务的「完成 / 放弃」用 `PUT /tasks/{id}/status`，学习日记保存是覆盖式的 `POST /diaries`
