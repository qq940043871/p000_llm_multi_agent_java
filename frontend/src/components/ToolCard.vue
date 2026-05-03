<template>
  <div class="tool-card card-hover">
    <div class="tool-header">
      <div class="tool-icon" :style="{ background: iconBg }">
        <ToolOutlined v-if="tool.category === 'CUSTOM'" />
        <VideoCameraOutlined v-else-if="tool.category === 'BUILTIN_VIDEO'" />
        <PictureOutlined v-else-if="tool.category === 'BUILTIN_IMAGE'" />
        <MessageOutlined v-else />
      </div>
      <div class="tool-type-badge" :class="categoryClass">{{ categoryLabel }}</div>
    </div>
    <h3 class="tool-name text-truncate">{{ tool.name }}</h3>
    <p class="tool-desc text-clamp-2">{{ tool.description || '暂无描述' }}</p>
    <!-- <div class="tool-info">
      <div class="info-row">
        <span class="info-label">函数名</span>
        <code class="info-value mono">{{ tool.functionName || '-' }}</code>
      </div>
      <div class="info-row">
        <span class="info-label">工具类型</span>
        <span class="zs-tag tag-default">{{ tool.toolType }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">绑定智能体</span>
        <span class="info-value">{{ tool.bindCount || 0 }} 个</span>
      </div>
    </div> -->
    <div class="tool-actions">
      <a-button size="small" type="primary" @click="$emit('test', tool)">测试</a-button>
      <a-button size="small" @click="$emit('edit', tool)">编辑</a-button>
      <a-popconfirm v-if="tool.category === 'CUSTOM'" title="确认删除？" @confirm="$emit('delete', tool)">
        <a-button size="small" danger>删除</a-button>
      </a-popconfirm>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { ToolOutlined, VideoCameraOutlined, PictureOutlined, MessageOutlined } from '@ant-design/icons-vue'
import type { Tool } from '@/api/types'

const props = defineProps<{ tool: Tool }>()
defineEmits(['test', 'edit', 'delete'])

const categoryLabel = computed(() => {
  const map: Record<string, string> = { BUILTIN_VIDEO: '内置·视频', BUILTIN_IMAGE: '内置·图片', BUILTIN_WECHAT: '内置·公众号', CUSTOM: '自定义' }
  return map[props.tool.category] || props.tool.category
})

const categoryClass = computed(() => {
  const map: Record<string, string> = { BUILTIN_VIDEO: 'builtin', BUILTIN_IMAGE: 'builtin', BUILTIN_WECHAT: 'builtin', CUSTOM: 'custom' }
  return map[props.tool.category] || 'custom'
})

const iconBg = computed(() => {
  const map: Record<string, string> = {
    BUILTIN_VIDEO: 'linear-gradient(135deg, #D946EF 0%, #7B3FC0 100%)',
    BUILTIN_IMAGE: 'linear-gradient(135deg, #FF3366 0%, #CC0033 100%)',
    BUILTIN_WECHAT: 'linear-gradient(135deg, #07C160 0%, #06AD56 100%)',
    CUSTOM: 'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)',
  }
  return map[props.tool.category] || 'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)'
})
</script>

<style scoped>
.tool-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--duration-normal) var(--ease-default);
  cursor: pointer;
}

.tool-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-md), var(--glow-purple);
  transform: translateY(-2px);
}

.tool-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.tool-icon {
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

.tool-type-badge {
  font-size: var(--text-xs);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}

.tool-type-badge.builtin {
  color: var(--color-accent-500);
  background: rgba(217, 70, 239, 0.1);
}

.tool-type-badge.custom {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
}

.tool-name {
  margin: 0 0 6px;
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.tool-desc {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin: 0 0 var(--space-4);
  line-height: 1.5;
  min-height: 39px;
}

.tool-info {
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
  padding: 4px 0;
}

.info-row + .info-row {
  border-top: 1px dashed var(--color-gray-300);
  margin-top: 4px;
  padding-top: 8px;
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

.info-value.mono {
  font-family: var(--font-mono);
  font-size: 11px;
  background: rgba(0, 240, 255, 0.05);
  padding: 1px 6px;
  border-radius: 4px;
  color: var(--color-primary-500);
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

.tag-default {
  color: var(--color-gray-500);
  background: rgba(42, 58, 92, 0.3);
}

.tool-actions {
  display: flex;
  gap: var(--space-2);
  border-top: 1px solid var(--card-border);
  padding-top: var(--space-3);
}

.tool-actions :deep(.ant-btn) {
  flex: 1;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}
</style>
