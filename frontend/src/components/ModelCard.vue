<template>
  <div class="model-card card-hover">
    <div class="model-header">
      <div class="model-icon" :style="{ background: iconBg }">
        <CloudServerOutlined />
      </div>
      <div class="model-provider-badge" :class="providerClass">{{ providerLabel }}</div>
    </div>
    <h3 class="model-name text-truncate">{{ config.name }}</h3>
    <p class="model-desc text-clamp-2">{{ config.description || '暂无描述' }}</p>
    <div class="model-info">
      <div class="info-row">
        <span class="info-label">Base URL</span>
        <code class="info-value mono url-value">{{ config.baseUrl || '-' }}</code>
      </div>
      <div class="info-row">
        <span class="info-label">API Key</span>
        <span class="info-value masked-value">{{ maskKey(config.apiKeyRef) }}</span>
      </div>
      <div class="info-row">
        <span class="info-label">状态</span>
        <div class="switch-wrapper">
          <a-switch size="small" :checked="config.enabled" @change="$emit('toggle', config)" />
          <span class="switch-label">{{ config.enabled ? '已启用' : '已禁用' }}</span>
        </div>
      </div>
    </div>
    <div class="model-actions">
      <a-button size="small" @click="$emit('edit', config)">编辑</a-button>
      <a-popconfirm title="确认删除？" @confirm="$emit('delete', config)">
        <a-button size="small" danger>删除</a-button>
      </a-popconfirm>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { CloudServerOutlined } from '@ant-design/icons-vue'
import type { McpConfig } from '@/api/types'

const props = defineProps<{ config: McpConfig }>()
defineEmits(['edit', 'delete', 'toggle'])

const providerMap: Record<string, { label: string; bg: string }> = {
  VOLCENGINE_CODING_PLAN: { label: '火山引擎', bg: 'linear-gradient(135deg, #FF6B2B 0%, #CC4400 100%)' },
  XIAOMI_CODING_PLAN: { label: '小米CP', bg: 'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)' },
  OPENAI_COMPATIBLE: { label: 'OpenAI兼容', bg: 'linear-gradient(135deg, #00FF88 0%, #00AA55 100%)' },
  CUSTOM: { label: '自定义', bg: 'linear-gradient(135deg, #6B7280 0%, #4B5563 100%)' },
}

const providerLabel = computed(() => providerMap[props.config.provider]?.label || props.config.provider)
const providerClass = computed(() => props.config.provider?.toLowerCase().replace(/_/g, '-'))
const iconBg = computed(() => providerMap[props.config.provider]?.bg || providerMap.CUSTOM.bg)

const maskKey = (key?: string) => {
  if (!key) return '-'
  return key.replace(/\${(.+)}/, (_, env) => `\${${env.substring(0, 4)}***}`)
}
</script>

<style scoped>
.model-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--duration-normal) var(--ease-default);
  cursor: pointer;
}

.model-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-md), var(--glow-orange);
  transform: translateY(-2px);
}

.model-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.model-icon {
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

.model-provider-badge {
  font-size: var(--text-xs);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}

.model-provider-badge.volcengine-coding-plan {
  color: var(--color-neon-orange);
  background: var(--color-neon-orange-dim);
}

.model-provider-badge.xiaomi-coding-plan {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
}

.model-provider-badge.openai-compatible {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
}

.model-provider-badge.custom {
  color: var(--color-gray-500);
  background: rgba(42, 58, 92, 0.3);
}

.model-name {
  margin: 0 0 6px;
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.model-desc {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin: 0 0 var(--space-4);
  line-height: 1.5;
  min-height: 39px;
}

.model-info {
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
  flex-shrink: 0;
}

.info-value {
  font-size: var(--text-xs);
  color: var(--color-gray-700);
  font-weight: var(--font-semibold);
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 160px;
}

.info-value.mono {
  font-family: var(--font-mono);
  font-size: 11px;
  background: rgba(0, 240, 255, 0.05);
  padding: 1px 6px;
  border-radius: 4px;
  color: var(--color-primary-500);
}

.url-value {
  font-size: 11px;
}

.masked-value {
  letter-spacing: 0.5px;
}

.switch-wrapper {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.switch-label {
  font-size: var(--text-xs);
  color: var(--color-gray-500);
}

.model-actions {
  display: flex;
  gap: var(--space-2);
  border-top: 1px solid var(--card-border);
  padding-top: var(--space-3);
}

.model-actions :deep(.ant-btn) {
  flex: 1;
  border-radius: var(--radius-sm);
  font-weight: var(--font-semibold);
}
</style>
