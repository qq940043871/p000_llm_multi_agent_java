<template>
  <div class="ws-card card-hover">
    <div class="ws-header">
      <div class="ws-icon" :style="{ background: modeGradient }">
        <ClusterOutlined />
      </div>
      <div class="ws-badges">
        <div v-if="workspace.isDefault" class="ws-default-badge">默认</div>
        <div v-if="workspace.localPath" class="ws-path-badge">
          <FolderOutlined /> 已绑定路径
        </div>
        <div class="ws-mode-badge" :class="modeClass">{{ modeLabel }}</div>
      </div>
    </div>
    <h3 class="ws-name text-truncate">{{ workspace.name }}</h3>
    <p class="ws-desc text-clamp-2">{{ workspace.description || '暂无描述' }}</p>
    <div class="ws-info">
      <div v-if="workspace.localPath" class="info-row">
        <span class="info-label">本地路径</span>
        <span class="info-value ws-path" :title="workspace.localPath">{{ workspace.localPath.length > 20 ? workspace.localPath.substring(0, 20) + '...' : workspace.localPath }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">协同模式</span>
        <span class="zs-tag" :class="modeTagClass">{{ modeLabel }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">创建时间</span>
        <span class="info-value">{{ formatTime(workspace.createdAt) }}</span>
      </div>
    </div>
    <div class="ws-actions">
      <a-button size="small" type="primary" @click="$emit('execute', workspace)">执行任务</a-button>
      <a-button size="small" @click="$emit('edit', workspace)">编辑</a-button>
      <a-popconfirm v-if="!workspace.isDefault" title="确认删除？" @confirm="$emit('delete', workspace)">
        <a-button size="small" danger>删除</a-button>
      </a-popconfirm>
      <a-button v-else size="small" danger disabled>删除</a-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ClusterOutlined, FolderOutlined } from '@ant-design/icons-vue'
import type { Workspace } from '@/api/types'

const props = defineProps<{ workspace: Workspace }>()
defineEmits(['execute', 'edit', 'delete'])

const modeMap: Record<string, { label: string; gradient: string; tagClass: string }> = {
  ROUTING: { label: '路由调度', gradient: 'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)', tagClass: 'tag-routing' },
  SEQUENTIAL: { label: '串行协作', gradient: 'linear-gradient(135deg, #00FF88 0%, #00AA55 100%)', tagClass: 'tag-sequential' },
  PARALLEL: { label: '并行协作', gradient: 'linear-gradient(135deg, #FF6B2B 0%, #CC4400 100%)', tagClass: 'tag-parallel' },
  SUPERVISOR: { label: '主管模式', gradient: 'linear-gradient(135deg, #D946EF 0%, #7B3FC0 100%)', tagClass: 'tag-supervisor' },
}

const modeLabel = computed(() => modeMap[props.workspace.mode]?.label || props.workspace.mode)
const modeGradient = computed(() => modeMap[props.workspace.mode]?.gradient || modeMap.ROUTING.gradient)
const modeClass = computed(() => props.workspace.mode?.toLowerCase())
const modeTagClass = computed(() => modeMap[props.workspace.mode]?.tagClass || 'tag-routing')

const formatTime = (t?: string) => {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 16)
}
</script>

<style scoped>
.ws-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--duration-normal) var(--ease-default);
  cursor: pointer;
}

.ws-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-md), var(--glow-green);
  transform: translateY(-2px);
}

.ws-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.ws-badges {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
}

.ws-icon {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  color: white;
  box-shadow: 0 0 15px rgba(0, 0, 0, 0.3);
}

.ws-mode-badge {
  font-size: var(--text-xs);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}

.ws-default-badge {
  font-size: var(--text-xs);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
  color: var(--color-warning-500);
  background: rgba(255, 204, 0, 0.1);
}

.ws-path-badge {
  font-size: var(--text-xs);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.ws-mode-badge.routing { color: var(--color-primary-500); background: rgba(0, 240, 255, 0.1); }
.ws-mode-badge.sequential { color: var(--color-success-500); background: rgba(0, 255, 136, 0.1); }
.ws-mode-badge.parallel { color: var(--color-neon-orange); background: var(--color-neon-orange-dim); }
.ws-mode-badge.supervisor { color: var(--color-accent-500); background: rgba(217, 70, 239, 0.1); }

.ws-name {
  margin: 0 0 6px;
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.ws-desc {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin: 0 0 var(--space-4);
  line-height: 1.5;
  min-height: 39px;
}

.ws-info {
  background: rgba(0, 0, 0, 0.2);
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  padding: var(--space-3);
  margin-bottom: var(--space-4);
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 5px 0;
}

.info-row + .info-row {
  border-top: 1px dashed var(--color-gray-300);
  margin-top: 4px;
  padding-top: 9px;
}

.info-label {
  font-size: var(--text-xs);
  color: var(--color-gray-500);
  font-weight: var(--font-medium);
}

.info-value {
  font-size: var(--text-xs);
  color: var(--color-gray-700);
  font-weight: var(--font-semibold);
}

.info-value.ws-path {
  color: var(--color-primary-500);
  font-family: var(--font-mono);
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 180px;
  white-space: nowrap;
}

.zs-tag {
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  font-weight: var(--font-semibold);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  border: none;
}

.tag-routing { color: var(--color-primary-500); background: rgba(0, 240, 255, 0.1); }
.tag-sequential { color: var(--color-success-500); background: rgba(0, 255, 136, 0.1); }
.tag-parallel { color: var(--color-neon-orange); background: var(--color-neon-orange-dim); }
.tag-supervisor { color: var(--color-accent-500); background: rgba(217, 70, 239, 0.1); }

.ws-actions {
  display: flex;
  gap: var(--space-2);
  border-top: 1px solid var(--card-border);
  padding-top: var(--space-3);
}

.ws-actions :deep(.ant-btn) {
  flex: 1;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}
</style>
