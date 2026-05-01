<template>
  <a-config-provider :locale="zhCN" :theme="themeConfig">
    <router-view />
  </a-config-provider>
</template>

<script setup lang="ts">
import zhCN from 'ant-design-vue/es/locale/zh_CN'
import { theme } from 'ant-design-vue'

const themeConfig = {
  algorithm: theme.darkAlgorithm,
  token: {
    colorPrimary: '#00F0FF',
    colorInfo: '#00F0FF',
    colorSuccess: '#00FF88',
    colorWarning: '#FFB800',
    colorError: '#FF3366',
    borderRadius: 8,
    fontFamily: "'Inter', 'PingFang SC', 'Microsoft YaHei', system-ui, sans-serif",
    fontSize: 14,
    controlHeight: 36,
  },
  components: {
    Button: {
      borderRadius: 6,
      fontWeight: 600,
    },
    Card: {
      borderRadiusLG: 12,
    },
    Input: {
      borderRadius: 6,
    },
    Select: {
      borderRadius: 6,
    },
    Tag: {
      borderRadiusSM: 6,
    },
    Modal: {
      borderRadiusLG: 12,
    },
    Table: {
      borderRadiusLG: 8,
    },
  },
}
</script>

<style>
/* ============================================================
   智枢 · 赛博朋克设计令牌系统 v2.0
   Cyberpunk Dark Theme — Neon + Glassmorphism
   ============================================================ */
:root {
  /* 品牌主色 — 霓虹青 */
  --color-primary-50: #0A1628;
  --color-primary-100: #0D1F3C;
  --color-primary-200: #122A50;
  --color-primary-300: #1A3A6B;
  --color-primary-400: #0088AA;
  --color-primary-500: #00F0FF;
  --color-primary-600: #33F3FF;
  --color-primary-700: #66F6FF;

  /* 辅助色 — 电紫 */
  --color-accent-50: #1A0A2E;
  --color-accent-100: #2D1B4E;
  --color-accent-200: #4A2D7A;
  --color-accent-300: #7B3FC0;
  --color-accent-400: #B24BF0;
  --color-accent-500: #D946EF;
  --color-accent-600: #E068F4;
  --color-accent-700: #E88DF7;

  /* 霓虹橙 — 用于重点高亮 */
  --color-neon-orange: #FF6B2B;
  --color-neon-orange-dim: rgba(255, 107, 43, 0.15);

  /* 语义色 */
  --color-success-500: #00FF88;
  --color-warning-500: #FFB800;
  --color-error-500: #FF3366;
  --color-info-500: #00F0FF;

  /* 深色背景系统 */
  --bg-base: #060B18;
  --bg-surface: #0C1225;
  --bg-elevated: #111A33;
  --bg-overlay: #162040;

  /* 中性色（暗色灰度） */
  --color-gray-50: #0C1225;
  --color-gray-100: #111A33;
  --color-gray-200: #1A2744;
  --color-gray-300: #2A3A5C;
  --color-gray-400: #4A5B7A;
  --color-gray-500: #6B7A99;
  --color-gray-600: #8B99B3;
  --color-gray-700: #B0BDD1;
  --color-gray-800: #D0D8E8;
  --color-gray-900: #ECF0F8;

  /* 字体 */
  --font-family: 'Inter', 'PingFang SC', 'Microsoft YaHei', system-ui, sans-serif;
  --font-mono: 'JetBrains Mono', 'Fira Code', monospace;

  /* 字号 */
  --text-xs: 12px;
  --text-sm: 13px;
  --text-base: 14px;
  --text-lg: 16px;
  --text-xl: 18px;
  --text-2xl: 22px;
  --text-3xl: 28px;

  /* 字重 */
  --font-regular: 400;
  --font-medium: 500;
  --font-semibold: 600;
  --font-bold: 700;

  /* 间距 */
  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-5: 20px;
  --space-6: 24px;
  --space-8: 32px;
  --space-10: 40px;
  --space-12: 48px;
  --space-16: 64px;

  /* 圆角 */
  --radius-sm: 6px;
  --radius-md: 8px;
  --radius-lg: 12px;
  --radius-xl: 16px;
  --radius-full: 9999px;

  /* 阴影 — 暗色发光 */
  --shadow-xs: 0 1px 3px rgba(0, 0, 0, 0.4);
  --shadow-sm: 0 2px 8px rgba(0, 0, 0, 0.5);
  --shadow-md: 0 4px 12px rgba(0, 0, 0, 0.5), 0 0 1px rgba(0, 240, 255, 0.05);
  --shadow-lg: 0 8px 24px rgba(0, 0, 0, 0.6), 0 0 2px rgba(0, 240, 255, 0.08);
  --shadow-xl: 0 16px 40px rgba(0, 0, 0, 0.7), 0 0 4px rgba(0, 240, 255, 0.1);

  /* 霓虹发光 */
  --glow-cyan: 0 0 20px rgba(0, 240, 255, 0.3), 0 0 40px rgba(0, 240, 255, 0.1);
  --glow-purple: 0 0 20px rgba(217, 70, 239, 0.3), 0 0 40px rgba(217, 70, 239, 0.1);
  --glow-orange: 0 0 20px rgba(255, 107, 43, 0.3), 0 0 40px rgba(255, 107, 43, 0.1);
  --glow-green: 0 0 20px rgba(0, 255, 136, 0.3), 0 0 40px rgba(0, 255, 136, 0.1);

  /* 过渡 */
  --duration-fast: 150ms;
  --duration-normal: 250ms;
  --duration-slow: 400ms;
  --ease-default: cubic-bezier(0.4, 0, 0.2, 1);

  /* 布局 */
  --header-height: 64px;
  --content-max-width: 1440px;

  /* 毛玻璃参数 */
  --glass-bg: rgba(12, 18, 37, 0.7);
  --glass-border: rgba(0, 240, 255, 0.08);
  --glass-blur: 16px;

  /* 卡片参数 */
  --card-bg: rgba(17, 26, 51, 0.6);
  --card-border: rgba(0, 240, 255, 0.1);
  --card-hover-border: rgba(0, 240, 255, 0.25);
}

/* ============================================================
   全局基础样式
   ============================================================ */
* {
  box-sizing: border-box;
  margin: 0;
  padding: 0;
}

html {
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
  text-rendering: optimizeLegibility;
}

body {
  font-family: var(--font-family);
  font-size: var(--text-base);
  line-height: 1.6;
  color: var(--color-gray-700);
  background-color: var(--bg-base);
  /* 网格背景 */
  background-image:
    linear-gradient(rgba(0, 240, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 240, 255, 0.03) 1px, transparent 1px);
  background-size: 40px 40px;
  background-attachment: fixed;
}

/* 自定义滚动条 — 暗色 */
::-webkit-scrollbar {
  width: 6px;
  height: 6px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  background: var(--color-gray-300);
  border-radius: var(--radius-full);
  transition: background var(--duration-fast);
}

::-webkit-scrollbar-thumb:hover {
  background: var(--color-gray-400);
}

/* 选中文字 */
::selection {
  background-color: rgba(0, 240, 255, 0.25);
  color: var(--color-gray-900);
}

/* 焦点环 — 霓虹色 */
::focus-visible {
  outline: 2px solid var(--color-primary-500);
  outline-offset: 2px;
  border-radius: var(--radius-sm);
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.3);
}

/* 减少动画偏好 */
@media (prefers-reduced-motion: reduce) {
  *, *::before, *::after {
    animation-duration: 0.01ms !important;
    animation-iteration-count: 1 !important;
    transition-duration: 0.01ms !important;
  }
}

/* ============================================================
   Ant Design 深色覆盖
   ============================================================ */

/* 按钮 */
.ant-btn {
  border-radius: var(--radius-sm) !important;
  font-weight: var(--font-semibold) !important;
  transition: all var(--duration-normal) var(--ease-default) !important;
}

.ant-btn-primary {
  background: linear-gradient(135deg, var(--color-primary-500) 0%, var(--color-accent-400) 100%) !important;
  border: none !important;
  color: #060B18 !important;
  box-shadow: 0 0 16px rgba(0, 240, 255, 0.25) !important;
}

.ant-btn-primary:hover:not(:disabled) {
  box-shadow: 0 0 24px rgba(0, 240, 255, 0.4), 0 0 48px rgba(0, 240, 255, 0.15) !important;
  transform: translateY(-1px);
}

.ant-btn-primary:active:not(:disabled) {
  transform: translateY(0);
}

.ant-btn-default {
  background: rgba(17, 26, 51, 0.8) !important;
  border-color: var(--color-gray-300) !important;
  color: var(--color-gray-600) !important;
}

.ant-btn-default:hover:not(:disabled) {
  border-color: var(--color-primary-500) !important;
  color: var(--color-primary-500) !important;
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.15) !important;
}

/* 卡片 */
.ant-card {
  border-radius: var(--radius-lg) !important;
  border: 1px solid var(--card-border) !important;
  background: var(--card-bg) !important;
  backdrop-filter: blur(var(--glass-blur)) !important;
  box-shadow: var(--shadow-sm) !important;
  transition: all var(--duration-normal) var(--ease-default) !important;
}

.ant-card:hover {
  border-color: var(--card-hover-border) !important;
  box-shadow: var(--shadow-md), var(--glow-cyan) !important;
}

.ant-card-head {
  border-bottom: 1px solid rgba(0, 240, 255, 0.08) !important;
  padding: 12px 20px !important;
  min-height: auto !important;
  color: var(--color-gray-800);
}

.ant-card-head-title {
  font-weight: var(--font-semibold) !important;
  font-size: var(--text-lg) !important;
  color: var(--color-gray-800) !important;
}

.ant-card-body {
  padding: 20px !important;
}

/* 表格 */
.ant-table {
  border-radius: var(--radius-md) !important;
  overflow: hidden;
  background: var(--card-bg) !important;
}

.ant-table-thead > tr > th {
  background: rgba(0, 240, 255, 0.05) !important;
  font-weight: var(--font-semibold) !important;
  color: var(--color-gray-500) !important;
  border-bottom: 1px solid rgba(0, 240, 255, 0.1) !important;
  font-size: var(--text-sm) !important;
}

.ant-table-tbody > tr > td {
  border-bottom: 1px solid rgba(0, 240, 255, 0.05) !important;
  color: var(--color-gray-600) !important;
  transition: background var(--duration-fast) !important;
}

.ant-table-tbody > tr:hover > td {
  background: rgba(0, 240, 255, 0.05) !important;
}

/* 模态框 */
.ant-modal-content {
  border-radius: var(--radius-lg) !important;
  background: var(--bg-elevated) !important;
  border: 1px solid var(--card-border);
  box-shadow: var(--shadow-xl) !important;
  overflow: hidden;
}

.ant-modal-header {
  padding: 16px 24px !important;
  background: rgba(0, 240, 255, 0.03) !important;
  border-bottom: 1px solid rgba(0, 240, 255, 0.08) !important;
}

.ant-modal-title {
  font-weight: var(--font-bold) !important;
  font-size: var(--text-lg) !important;
  color: var(--color-gray-800) !important;
}

.ant-modal-body {
  padding: 24px !important;
}

.ant-modal-close {
  color: var(--color-gray-500) !important;
}

.ant-modal-close:hover {
  color: var(--color-primary-500) !important;
}

/* 输入框 — 仅覆盖赛博朋克特效 */
.ant-input,
.ant-select-selector,
.ant-input-number,
.ant-picker {
  border-radius: var(--radius-sm) !important;
  transition: all var(--duration-fast) var(--ease-default) !important;
}

.ant-input:focus,
.ant-select-selector:focus,
.ant-input-focused .ant-select-selector,
.ant-input-number:focus,
.ant-picker-focused {
  box-shadow: 0 0 0 3px rgba(0, 240, 255, 0.15), 0 0 15px rgba(0, 240, 255, 0.2) !important;
}

/* 标签 */
.ant-tag {
  border-radius: var(--radius-sm) !important;
  font-weight: var(--font-medium) !important;
  font-size: var(--text-xs) !important;
  border: none !important;
  padding: 2px 10px !important;
}

/* 开关 */
.ant-switch {
  background: var(--color-gray-300) !important;
}

.ant-switch-checked {
  background: var(--color-primary-500) !important;
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.4) !important;
}

/* 分页 */
.ant-pagination-item {
  background: rgba(17, 26, 51, 0.6) !important;
  border-color: var(--color-gray-300) !important;
}

.ant-pagination-item a {
  color: var(--color-gray-600) !important;
}

.ant-pagination-item-active {
  background: var(--color-primary-500) !important;
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 10px rgba(0, 240, 255, 0.3) !important;
}

.ant-pagination-item-active a {
  color: #060B18 !important;
}

/* 提示 */
.ant-tooltip-inner {
  border-radius: var(--radius-sm) !important;
  box-shadow: var(--shadow-md) !important;
  font-size: var(--text-sm) !important;
  background: var(--bg-elevated) !important;
  border: 1px solid var(--card-border);
}

.ant-tooltip-arrow::before {
  background: var(--bg-elevated) !important;
}

/* 空状态 */
.ant-empty-description {
  color: var(--color-gray-500) !important;
  font-size: var(--text-sm) !important;
}

/* 折叠面板 */
.ant-collapse {
  border-radius: var(--radius-md) !important;
  border: 1px solid var(--card-border) !important;
  background: var(--card-bg) !important;
}

.ant-collapse-header {
  font-weight: var(--font-medium) !important;
  color: var(--color-gray-700) !important;
}

/* Spin */
.ant-spin-text {
  color: var(--color-gray-600) !important;
}

/* Dropdown */
.ant-dropdown-menu {
  background: var(--bg-elevated) !important;
  border: 1px solid var(--card-border) !important;
  border-radius: var(--radius-md) !important;
  box-shadow: var(--shadow-lg) !important;
}

.ant-dropdown-menu-item {
  color: rgba(255, 255, 255, 0.85) !important;
}

.ant-dropdown-menu-item:hover {
  background: rgba(0, 240, 255, 0.15) !important;
}

.ant-dropdown-menu-item-danger {
  color: var(--color-error-500) !important;
}

/* Select 下拉菜单 */
.ant-select-dropdown {
  background: var(--bg-elevated) !important;
  border: 1px solid var(--card-border) !important;
  border-radius: var(--radius-md) !important;
}

.ant-select-item-option-content {
  color: rgba(255, 255, 255, 0.85) !important;
}

.ant-select-item-option:hover {
  background: rgba(0, 240, 255, 0.1) !important;
}

.ant-select-item-option-selected {
  background: rgba(0, 240, 255, 0.15) !important;
}

.ant-select-item-option-selected .ant-select-item-option-content {
  color: var(--color-primary-500) !important;
}

/* Popconfirm */
.ant-popconfirm-content {
  background: var(--bg-elevated) !important;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md) !important;
}

.ant-popconfirm-message-title {
  color: var(--color-gray-700) !important;
}

/* Breadcrumb */
.ant-breadcrumb-link a {
  color: var(--color-gray-500) !important;
}

.ant-breadcrumb-separator {
  color: var(--color-gray-400) !important;
}

/* ============================================================
   动画 — 赛博朋克
   ============================================================ */
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes pulse {
  0%, 100% {
    opacity: 1;
  }
  50% {
    opacity: 0.5;
  }
}

@keyframes neonPulse {
  0%, 100% {
    filter: brightness(1);
  }
  50% {
    filter: brightness(1.3);
  }
}

@keyframes scanline {
  0% {
    transform: translateY(-100%);
  }
  100% {
    transform: translateY(100vh);
  }
}

@keyframes glow {
  0%, 100% {
    box-shadow: 0 0 5px rgba(0, 240, 255, 0.2), 0 0 10px rgba(0, 240, 255, 0.1);
  }
  50% {
    box-shadow: 0 0 15px rgba(0, 240, 255, 0.4), 0 0 30px rgba(0, 240, 255, 0.15);
  }
}

@keyframes spin {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
  }
}

.fade-in-up {
  animation: fadeInUp 0.4s var(--ease-default) both;
}

.pulse {
  animation: pulse 2s ease-in-out infinite;
}

.neon-pulse {
  animation: neonPulse 3s ease-in-out infinite;
}

.glow {
  animation: glow 3s ease-in-out infinite;
}

/* 工具类 */
.card-hover {
  transition: all var(--duration-normal) var(--ease-default) !important;
}

.card-hover:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md), var(--glow-cyan) !important;
}

.text-truncate {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.text-clamp-2 {
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

/* 毛玻璃面板通用类 */
.glass-panel {
  background: var(--glass-bg);
  backdrop-filter: blur(var(--glass-blur));
  -webkit-backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-lg);
}

/* 霓虹分割线 */
.neon-divider {
  height: 1px;
  background: linear-gradient(90deg, transparent, var(--color-primary-500), transparent);
  opacity: 0.3;
}
</style>
