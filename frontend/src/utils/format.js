/**
 * 通用格式化工具
 */

//日期时间格式化: 2026-12-03T21:52:58 -> 2026-12-03 21:52:58
export const formatDateTime = (value) => {
  if (!value) return '';
  return String(value).replace('T', ' ').substring(0, 19);
};
