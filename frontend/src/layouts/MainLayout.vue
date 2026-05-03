<template>
  <div class="layout-wrapper">
    <!-- 顶部导航栏 -->
    <header class="top-nav">
      <div class="nav-inner">
        <!-- Logo + 品牌 -->
        <div class="nav-brand" @click="router.push('/')">
          <div class="brand-icon">
            <svg viewBox="0 0 32 32" width="28" height="28" fill="none">
              <circle cx="16" cy="16" r="14" fill="url(#brand-grad)" />
              <path d="M16 8v4m0 8v4m-8-8h4m8 0h4m-5.5-5.5l-2.8 2.8m0 5.6l-2.8 2.8m8.4-11.2l-2.8 2.8m0 5.6l2.8 2.8" stroke="white" stroke-width="1.5" stroke-linecap="round"/>
              <circle cx="16" cy="16" r="4" fill="white" fill-opacity="0.9"/>
              <defs>
                <linearGradient id="brand-grad" x1="2" y1="2" x2="30" y2="30">
                  <stop stop-color="#00F0FF"/>
                  <stop offset="1" stop-color="#D946EF"/>
                </linearGradient>
              </defs>
            </svg>
          </div>
          <span class="brand-text">智枢</span>
        </div>

        <!-- 导航菜单 -->
        <nav class="nav-menu">
          <div
            v-for="item in menuItems"
            :key="item.path"
            :class="['nav-item', { active: isActive(item.path) }]"
            @click="navigateTo(item.path)"
          >
            <div class="nav-icon">
              <component :is="item.icon" />
            </div>
            <span class="nav-label">{{ item.label }}</span>
            <span v-if="item.badge" class="nav-badge">{{ item.badge }}</span>
          </div>
        </nav>

        <!-- 右侧操作区 -->
        <div class="nav-right">
          <!-- 全局搜索 -->
          <div class="global-search" @click="showSearchTip">
            <SearchOutlined class="search-icon" />
            <span class="search-placeholder">搜索...</span>
            <span class="search-shortcut">⌘K</span>
          </div>

          <a-tooltip title="通知" placement="bottom">
            <div class="nav-action">
              <BellOutlined />
              <span class="action-dot"></span>
            </div>
          </a-tooltip>

          <div class="nav-user">
            <div class="user-avatar">管</div>
          </div>
        </div>
      </div>
      <!-- 底部霓虹线 -->
      <div class="nav-glow-line"></div>
    </header>

    <!-- 主内容区 -->
    <main class="main-content">
      <router-view v-slot="{ Component }">
        <transition name="page-fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  DashboardOutlined,
  RobotOutlined,
  ToolOutlined,
  ApiOutlined,
  ClusterOutlined,
  SearchOutlined,
  BellOutlined,
  AppstoreOutlined,
} from '@ant-design/icons-vue'

const router = useRouter()
const route = useRoute()

const menuItems = [
  { path: '/dashboard', label: '仪表盘', icon: DashboardOutlined, badge: '' },
  { path: '/agents', label: '智能体', icon: RobotOutlined, badge: '' },
  { path: '/tools', label: '工具箱', icon: ToolOutlined, badge: '' },
  { path: '/skill-store', label: '技能商店', icon: AppstoreOutlined, badge: '' },
  { path: '/skill-management', label: '技能管理', icon: ApiOutlined, badge: '' },
  { path: '/mcp', label: '模型中心', icon: ApiOutlined, badge: '' },
  { path: '/workspaces', label: '工作空间', icon: ClusterOutlined, badge: '' },
]

const isActive = (path: string) => {
  if (path === '/dashboard') return route.path === '/dashboard' || route.path === '/'
  return route.path.startsWith(path)
}

const navigateTo = (path: string) => {
  router.push(path)
}

const showSearchTip = () => {
  message.info('全局搜索功能开发中，敬请期待')
}
</script>

<style scoped>
/* ============================================================
   布局容器
   ============================================================ */
.layout-wrapper {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  background: var(--bg-base);
}

/* ============================================================
   顶部导航栏
   ============================================================ */
.top-nav {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(6, 11, 24, 0.85);
  backdrop-filter: blur(20px);
  -webkit-backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba(0, 240, 255, 0.08);
}

.nav-inner {
  max-width: var(--content-max-width);
  width: 100%;
  margin: 0 auto;
  height: var(--header-height);
  display: flex;
  align-items: center;
  padding: 0 var(--space-6);
  gap: var(--space-8);
}

/* Logo */
.nav-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  transition: all var(--duration-fast);
  flex-shrink: 0;
}

.nav-brand:hover {
  opacity: 0.9;
}

.brand-icon {
  width: 32px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: center;
  filter: drop-shadow(0 0 8px rgba(0, 240, 255, 0.3));
}

.brand-text {
  font-size: 20px;
  font-weight: var(--font-bold);
  letter-spacing: 2px;
  background: linear-gradient(135deg, var(--color-primary-500) 0%, var(--color-accent-500) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  text-shadow: none;
}

/* 导航菜单 */
.nav-menu {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  flex: 1;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--duration-fast) var(--ease-default);
  color: var(--color-gray-500);
  position: relative;
  white-space: nowrap;
  font-size: var(--text-sm);
  font-weight: var(--font-medium);
}

.nav-item:hover {
  background: rgba(0, 240, 255, 0.06);
  color: var(--color-gray-700);
}

.nav-item.active {
  background: rgba(0, 240, 255, 0.1);
  color: var(--color-primary-500);
}

.nav-item.active::after {
  content: '';
  position: absolute;
  bottom: -8px;
  left: 50%;
  transform: translateX(-50%);
  width: 24px;
  height: 2px;
  background: var(--color-primary-500);
  border-radius: 1px;
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.5);
}

.nav-icon {
  width: 18px;
  height: 18px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
}

.nav-label {
  font-weight: var(--font-medium);
}

.nav-badge {
  font-size: 11px;
  background: var(--color-accent-500);
  color: #060B18;
  padding: 1px 6px;
  border-radius: var(--radius-full);
  font-weight: var(--font-bold);
}

/* 右侧 */
.nav-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-shrink: 0;
}

/* 全局搜索 */
.global-search {
  height: 36px;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 14px;
  background: rgba(17, 26, 51, 0.6);
  border: 1px solid rgba(0, 240, 255, 0.1);
  border-radius: var(--radius-full);
  cursor: pointer;
  transition: all var(--duration-fast) var(--ease-default);
  min-width: 180px;
}

.global-search:hover {
  border-color: rgba(0, 240, 255, 0.25);
  background: rgba(17, 26, 51, 0.8);
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.1);
}

.search-icon {
  color: var(--color-gray-400);
  font-size: 14px;
}

.search-placeholder {
  flex: 1;
  font-size: var(--text-sm);
  color: var(--color-gray-400);
}

.search-shortcut {
  font-size: 11px;
  color: var(--color-gray-500);
  background: rgba(0, 240, 255, 0.06);
  border: 1px solid rgba(0, 240, 255, 0.1);
  padding: 1px 6px;
  border-radius: 4px;
  font-weight: var(--font-medium);
  font-family: var(--font-mono);
}

/* 操作按钮 */
.nav-action {
  width: 36px;
  height: 36px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--duration-fast);
  color: var(--color-gray-500);
  position: relative;
}

.nav-action:hover {
  background: rgba(0, 240, 255, 0.08);
  color: var(--color-primary-500);
}

.action-dot {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 6px;
  height: 6px;
  background: var(--color-error-500);
  border-radius: var(--radius-full);
  border: 1.5px solid var(--bg-base);
  box-shadow: 0 0 6px rgba(255, 51, 102, 0.5);
}

/* 用户头像 */
.nav-user {
  cursor: pointer;
}

.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-full);
  background: linear-gradient(135deg, var(--color-primary-500) 0%, var(--color-accent-500) 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #060B18;
  font-weight: var(--font-bold);
  font-size: var(--text-sm);
  transition: all var(--duration-fast);
  box-shadow: 0 0 10px rgba(0, 240, 255, 0.2);
}

.user-avatar:hover {
  transform: scale(1.08);
  box-shadow: 0 0 16px rgba(0, 240, 255, 0.4);
}

/* 底部霓虹发光线 */
.nav-glow-line {
  height: 1px;
  background: linear-gradient(
    90deg,
    transparent 0%,
    rgba(0, 240, 255, 0.3) 20%,
    var(--color-primary-500) 50%,
    rgba(217, 70, 239, 0.3) 80%,
    transparent 100%
  );
  animation: glow 4s ease-in-out infinite;
  opacity: 0.6;
}

/* ============================================================
   主内容区
   ============================================================ */
.main-content {
  flex: 1;
  padding: var(--space-6);
  max-width: var(--content-max-width);
  width: 100%;
  margin: 0 auto;
}

/* ============================================================
   过渡动画
   ============================================================ */
.page-fade-enter-active {
  animation: fadeInUp 0.3s var(--ease-default);
}

.page-fade-leave-active {
  opacity: 0;
  transition: opacity 0.15s;
}

/* ============================================================
   响应式
   ============================================================ */
@media (max-width: 1024px) {
  .nav-inner {
    padding: 0 var(--space-4);
    gap: var(--space-4);
  }

  .nav-label {
    display: none;
  }

  .nav-item {
    padding: 8px 12px;
  }

  .global-search {
    min-width: 120px;
  }

  .search-placeholder {
    display: none;
  }
}

@media (max-width: 768px) {
  .nav-inner {
    padding: 0 var(--space-3);
    gap: var(--space-2);
  }

  .nav-item {
    padding: 8px 10px;
  }

  .nav-item.active::after {
    width: 16px;
  }

  .main-content {
    padding: var(--space-4);
  }

  .global-search {
    display: none;
  }
}
</style>
