import request from "@/utils/request";

//登录
export const loginApi = (data) => request.post("/login", data);

//注册
export const registerApi = (data) => request.post("/register", data);