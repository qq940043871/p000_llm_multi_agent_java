<template>
  <div>
    <div class="page-header">
      <a-button type="text" @click="router.back()" class="back-btn">
        <template #icon><ArrowLeftOutlined /></template>
        返回
      </a-button>
      <h2 class="page-title">执行任务 · {{ workspace?.name || '' }}</h2>
    </div>

    <div class="execute-layout">
      <!-- 左侧：任务输入与结果 -->
      <div class="execute-main">
        <div class="input-card">
          <div class="card-label">任务描述</div>
          <a-textarea
            v-model:value="taskInput"
            :rows="5"
            placeholder="输入你想要完成的任务描述..."
            class="task-input"
          />
          <div class="input-actions">
            <a-button type="primary" :loading="executing" @click="handleExecute" :disabled="!taskInput.trim()">
              <template #icon><ThunderboltOutlined /></template>
              执行任务
            </a-button>
          </div>
        </div>

        <div class="result-card" v-if="executionResult">
          <div class="card-label">执行结果</div>
          <div class="result-meta">
            <span class="meta-item">
              <span class="meta-label">执行ID</span>
              <code class="meta-value mono">{{ executionResult.executionId }}</code>
            </span>
            <span class="meta-item">
              <span class="meta-label">Thread</span>
              <code class="meta-value mono">{{ executionResult.threadId }}</code>
            </span>
            <span class="meta-item">
              <span class="meta-label">状态</span>
              <span class="zs-tag" :class="statusClass">{{ executionResult.status }}</span>
            </span>
            <span class="meta-item">
              <span class="meta-label">耗时</span>
              <span class="meta-value">{{ executionResult.durationMs }}ms</span>
            </span>
          </div>
          <div class="result-output">
            <pre class="output-pre">{{ executionResult.output }}</pre>
          </div>
        </div>
      </div>

      <!-- 右侧：执行历史 -->
      <div class="execute-sidebar">
        <div class="sidebar-card">
          <div class="card-label">执行历史</div>
          <a-table
            :columns="historyColumns"
            :data-source="history?.records"
            :loading="historyLoading"
            :pagination="false"
            size="small"
            row-key="id"
            class="history-table"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'status'">
                <span class="zs-tag" :class="getStatusClass(record.executionStatus)">
                  {{ record.executionStatus }}
                </span>
              </template>
              <template v-if="column.key === 'durationMs'">
                {{ record.durationMs }}ms
              </template>
            </template>
          </a-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useRequest } from 'vue-request'
import { ArrowLeftOutlined, ThunderboltOutlined } from '@ant-design/icons-vue'
import { workspaceApi } from '@/api/workspace'
import type { Workspace } from '@/api/types'

const router = useRouter()
const route = useRoute()
const workspaceId = Number(route.params.id)
const workspace = ref<Workspace | null>(null)
const taskInput = ref('')
const executing = ref(false)
const executionResult = ref<any>(null)

const historyColumns = [
  { title: 'ID', dataIndex: 'id', key: 'id', width: 50 },
  { title: '状态', dataIndex: 'executionStatus', key: 'status', width: 80 },
  { title: '耗时', dataIndex: 'durationMs', key: 'durationMs', width: 70 },
  { title: '时间', dataIndex: 'createdAt', key: 'createdAt' },
]

const { data: history, loading: historyLoading, run: fetchHistory } = useRequest(
  () => workspaceApi.listExecutions(workspaceId, { page: 0, size: 20 }),
  { manual: false },
)

onMounted(async () => {
  workspace.value = await workspaceApi.getById(workspaceId)
})

const handleExecute = async () => {
  if (!taskInput.value.trim()) return
  executing.value = true
  try {
    executionResult.value = await workspaceApi.executeTask({
      workspaceId,
      input: taskInput.value,
    })
    fetchHistory()
  } finally {
    executing.value = false
  }
}

const statusClass = computed(() => {
  const status = executionResult.value?.status
  const map: Record<string, string> = {
    SUCCESS: 'tag-success',
    FAILED: 'tag-error',
    RUNNING: 'tag-running',
    PENDING: 'tag-default',
    TIMEOUT: 'tag-warning',
  }
  return map[status] || 'tag-default'
})

const getStatusClass = (status: string) => {
  const map: Record<string, string> = {
    SUCCESS: 'tag-success',
    FAILED: 'tag-error',
    RUNNING: 'tag-running',
    PENDING: 'tag-default',
    TIMEOUT: 'tag-warning',
  }
  return map[status] || 'tag-default'
}
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-6);
}

.back-btn {
  color: var(--color-gray-500) !important;
  padding: 0 !important;
}

.back-btn:hover {
  color: var(--color-primary-500) !important;
}

.page-title {
  font-size: var(--text-xl);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  margin: 0;
}

.execute-layout {
  display: grid;
  grid-template-columns: 1fr 340px;
  gap: var(--space-5);
}

.execute-main {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.input-card,
.result-card,
.sidebar-card {
  background: white;
  border: 1px solid var(--color-gray-200);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
}

.card-label {
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: var(--color-gray-700);
  margin-bottom: var(--space-3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.task-input {
  border-radius: var(--radius-md) !important;
  border-color: var(--color-gray-300) !important;
}

.task-input:focus {
  border-color: var(--color-primary-400) !important;
  box-shadow: 0 0 0 3px rgba(249, 115, 22, 0.1) !important;
}

.input-actions {
  margin-top: var(--space-4);
}

.result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
  padding: var(--space-3);
  background: var(--color-gray-50);
  border-radius: var(--radius-md);
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6px;
}

.meta-label {
  font-size: var(--text-xs);
  color: var(--color-gray-500);
}

.meta-value {
  font-size: var(--text-xs);
  color: var(--color-gray-700);
  font-weight: var(--font-semibold);
}

.meta-value.mono {
  font-family: var(--font-mono);
  font-size: 11px;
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

.tag-success { color: var(--color-success-500); background: rgba(16, 185, 129, 0.1); }
.tag-error { color: var(--color-error-500); background: rgba(239, 68, 68, 0.1); }
.tag-running { color: var(--color-primary-500); background: var(--color-primary-50); }
.tag-warning { color: var(--color-warning-500); background: rgba(245, 158, 11, 0.1); }
.tag-default { color: var(--color-gray-600); background: var(--color-gray-100); }

.output-pre {
  font-size: var(--text-sm);
  font-family: var(--font-mono);
  max-height: 400px;
  overflow: auto;
  background: var(--color-gray-900);
  color: #E5E7EB;
  padding: var(--space-4);
  border-radius: var(--radius-md);
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  margin: 0;
}

.execute-sidebar {
  display: flex;
  flex-direction: column;
}

.history-table {
  font-size: var(--text-sm);
}

@media (max-width: 768px) {
  .execute-layout {
    grid-template-columns: 1fr;
  }
}
</style>
