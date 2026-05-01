<template>
  <div class="agent-card card-hover" @click="$emit('debug', agent)">
    <div class="card-cover" :style="{ background: gradient }">
      <div class="cover-pattern"></div>
      <div class="cover-scanline"></div>
      <div class="cover-avatar">
        <RobotOutlined />
      </div>
      <div class="cover-status" :class="statusClass">
        <span class="status-indicator"></span>
      </div>
    </div>
    <div class="card-body">
      <div class="card-head">
        <h3 class="card-name text-truncate">{{ agent.name }}</h3>
        <span class="card-version">v{{ agent.version || '1.0' }}</span>
      </div>
      <p class="card-desc text-clamp-2">{{ agent.description || '暂无描述' }}</p>
      <div class="card-tags">
        <span v-if="agent.isDefault" class="zs-tag tag-warning">默认</span>
        <span class="zs-tag" :class="`tag-${agent.status === 'ENABLED' ? 'success' : 'error'}`">
          {{ agent.status === 'ENABLED' ? '启用' : '禁用' }}
        </span>
        <span class="zs-tag tag-info">{{ providerLabel }}</span>
        <span v-if="agent.modelName" class="zs-tag tag-default">{{ agent.modelName }}</span>
      </div>
      <div class="card-meta">
        <span class="meta-item">
          <ClockCircleOutlined />
          {{ formatTime(agent.createdAt) }}
        </span>
      </div>
    </div>
    <!-- Hover 操作浮层 -->
    <div class="card-actions">
      <a-tooltip title="调试">
        <button class="action-btn" @click.stop="$emit('debug', agent)">
          <BugOutlined />
        </button>
      </a-tooltip>
      <a-tooltip title="编辑">
        <button class="action-btn" @click.stop="$emit('edit', agent)">
          <EditOutlined />
        </button>
      </a-tooltip>
      <a-tooltip title="更多">
        <a-dropdown :trigger="['click']" @click.stop>
          <button class="action-btn" @click.stop>
            <EllipsisOutlined />
          </button>
          <template #overlay>
            <a-menu @click="({ key }: any) => $emit(key, agent)">
              <a-menu-item key="copy">
                <CopyOutlined /> 复制
              </a-menu-item>
              <a-menu-item key="toggle">
                {{ agent.status === 'ENABLED' ? '禁用' : '启用' }}
              </a-menu-item>
              <a-menu-item v-if="!agent.isDefault" key="delete" danger>
                <DeleteOutlined /> 删除
              </a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
      </a-tooltip>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import {
  RobotOutlined,
  ClockCircleOutlined,
  BugOutlined,
  EditOutlined,
  EllipsisOutlined,
  CopyOutlined,
  DeleteOutlined,
} from '@ant-design/icons-vue'
import type { Agent } from '@/api/types'

const props = defineProps<{ agent: Agent }>()
defineEmits(['debug', 'edit', 'copy', 'toggle', 'delete'])

const gradients = [
  'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)',
  'linear-gradient(135deg, #D946EF 0%, #7B3FC0 100%)',
  'linear-gradient(135deg, #00FF88 0%, #00AA55 100%)',
  'linear-gradient(135deg, #FF6B2B 0%, #CC4400 100%)',
  'linear-gradient(135deg, #FFB800 0%, #CC8800 100%)',
  'linear-gradient(135deg, #FF3366 0%, #CC0033 100%)',
]

const gradient = computed(() => {
  const idx = (props.agent.id || 0) % gradients.length
  return gradients[idx]
})

const statusClass = computed(() => props.agent.status === 'ENABLED' ? 'active' : 'inactive')

const providerLabel = computed(() => {
  const map: Record<string, string> = {
    VOLCENGINE_CODING_PLAN: '火山引擎',
    XIAOMI_CODING_PLAN: '小米',
    XIAOMI: '小米',
  }
  return map[props.agent.provider] || props.agent.provider || '-'
})

const formatTime = (t?: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}
</script>

<style scoped>
.agent-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
  cursor: pointer;
  position: relative;
  transition: all var(--duration-normal) var(--ease-default);
}

.agent-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-md), var(--glow-cyan);
  transform: translateY(-2px);
}

.agent-card:hover .card-actions {
  opacity: 1;
  transform: translateY(0);
}

/* 封面 */
.card-cover {
  height: 88px;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

.cover-pattern {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 20% 50%, rgba(255,255,255,0.15) 0%, transparent 50%),
    radial-gradient(circle at 80% 20%, rgba(255,255,255,0.1) 0%, transparent 40%);
}

.cover-scanline {
  position: absolute;
  inset: 0;
  background: repeating-linear-gradient(
    0deg,
    transparent,
    transparent 2px,
    rgba(0, 0, 0, 0.05) 2px,
    rgba(0, 0, 0, 0.05) 4px
  );
  pointer-events: none;
}

.cover-avatar {
  width: 48px;
  height: 48px;
  background: rgba(0, 0, 0, 0.3);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: white;
  backdrop-filter: blur(8px);
  box-shadow: 0 0 20px rgba(0, 0, 0, 0.3);
  z-index: 1;
}

.cover-status {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 2;
}

.status-indicator {
  display: block;
  width: 8px;
  height: 8px;
  border-radius: var(--radius-full);
  border: 2px solid rgba(0, 0, 0, 0.3);
}

.cover-status.active .status-indicator {
  background: var(--color-success-500);
  box-shadow: 0 0 10px rgba(0, 255, 136, 0.6);
  animation: pulse 2s ease-in-out infinite;
}

.cover-status.inactive .status-indicator {
  background: var(--color-gray-400);
}

/* 内容区 */
.card-body {
  padding: 14px 16px 16px;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.card-name {
  margin: 0;
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  max-width: 180px;
}

.card-version {
  font-size: var(--text-xs);
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
  padding: 1px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
  flex-shrink: 0;
  border: 1px solid rgba(0, 240, 255, 0.2);
}

.card-desc {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin: 0 0 10px;
  line-height: 1.5;
  min-height: 39px;
}

/* 自定义标签 */
.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 10px;
}

.zs-tag {
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  font-weight: var(--font-semibold);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  border: none;
  line-height: 1.5;
}

.tag-success {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
}

.tag-error {
  color: var(--color-error-500);
  background: rgba(255, 51, 102, 0.1);
}

.tag-info {
  color: var(--color-accent-500);
  background: rgba(217, 70, 239, 0.1);
}

.tag-warning {
  color: var(--color-warning-500, #FFB800);
  background: rgba(255, 184, 0, 0.1);
  border: 1px solid rgba(255, 184, 0, 0.2);
}

.tag-default {
  color: var(--color-gray-500);
  background: rgba(42, 58, 92, 0.3);
}

.card-meta {
  font-size: var(--text-xs);
  color: var(--color-gray-400);
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

/* 操作浮层 */
.card-actions {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  justify-content: center;
  gap: 4px;
  padding: 10px 16px;
  background: linear-gradient(to top, rgba(6, 11, 24, 0.95) 60%, rgba(6, 11, 24, 0));
  opacity: 0;
  transform: translateY(8px);
  transition: all var(--duration-normal) var(--ease-default);
  z-index: 5;
}

.action-btn {
  width: 32px;
  height: 32px;
  border: 1px solid var(--color-gray-300);
  border-radius: var(--radius-sm);
  background: rgba(17, 26, 51, 0.8);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: var(--color-gray-500);
  transition: all var(--duration-fast);
  backdrop-filter: blur(8px);
}

.action-btn:hover {
  border-color: var(--color-primary-500);
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.2);
}
</style>
