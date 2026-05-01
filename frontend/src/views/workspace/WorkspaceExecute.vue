<template>
  <div class="execute-page">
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
        <div class="input-card glass-card">
          <div class="card-label">
            <ThunderboltOutlined class="label-icon" />
            任务描述
          </div>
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

        <div class="result-card glass-card" v-if="streamOutput || executionResult">
          <div class="card-label">
            <CodeOutlined class="label-icon" />
            执行结果
          </div>
          <div class="result-meta" v-if="executionResult">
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
          <div class="stream-progress" v-if="executing">
            <div class="progress-steps" v-if="progressSteps.length">
              <div v-for="(step, idx) in progressSteps" :key="idx" class="progress-step">
                <span class="step-badge">{{ step.step || step.mode || idx + 1 }}</span>
                <span class="step-text">{{ step.agentName || step.status || '执行中...' }}</span>
              </div>
            </div>
            <div class="typing-indicator" v-if="!streamOutput">
              <span></span><span></span><span></span>
            </div>
          </div>
          <div class="result-output">
            <pre class="output-pre">{{ streamOutput || executionResult?.output }}</pre>
          </div>
        </div>
      </div>

      <!-- 右侧：执行历史 -->
      <div class="execute-sidebar">
        <div class="sidebar-card glass-card">
          <div class="card-label">
            <HistoryOutlined class="label-icon" />
            执行历史
          </div>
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
import { ArrowLeftOutlined, ThunderboltOutlined, CodeOutlined, HistoryOutlined } from '@ant-design/icons-vue'
import { workspaceApi } from '@/api/workspace'
import type { Workspace } from '@/api/types'

const router = useRouter()
const route = useRoute()
const workspaceId = Number(route.params.id)
const workspace = ref<Workspace | null>(null)
const taskInput = ref('')
const executing = ref(false)
const executionResult = ref<any>(null)
const streamOutput = ref('')
const progressSteps = ref<any[]>([])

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
  streamOutput.value = ''
  progressSteps.value = []
  executionResult.value = null

  try {
    for await (const { event, data } of workspaceApi.executeTaskStream({
      workspaceId,
      input: taskInput.value,
    })) {
      if (event === 'start') {
        try {
          const parsed = JSON.parse(data)
          console.log('[工作区流式] 开始执行:', parsed)
        } catch {}
      } else if (event === 'progress') {
        try {
          const parsed = JSON.parse(data)
          progressSteps.value.push(parsed)
          console.log('[工作区流式] 进度:', parsed)
        } catch {}
      } else if (event === 'agent-output') {
        try {
          const parsed = JSON.parse(data)
          if (parsed.output) {
            streamOutput.value += (streamOutput.value ? '\n\n' : '') + 
              `### ${parsed.agentName || 'Agent'}\n${parsed.output}`
          }
          console.log('[工作区流式] Agent输出:', parsed.agentName, parsed.output?.length)
        } catch {}
      } else if (event === 'done') {
        try {
          const parsed = JSON.parse(data)
          executionResult.value = {
            executionId: parsed.executionId,
            threadId: parsed.threadId,
            status: 'SUCCESS',
            durationMs: parsed.durationMs,
            output: parsed.output || streamOutput.value,
          }
          if (parsed.output && !streamOutput.value) {
            streamOutput.value = parsed.output
          }
          console.log('[工作区流式] 执行完成:', parsed.durationMs + 'ms')
        } catch {}
      } else if (event === 'error') {
        streamOutput.value += (streamOutput.value ? '\n\n' : '') + `[错误] ${data}`
        executionResult.value = {
          status: 'FAILED',
          output: data,
        }
        console.error('[工作区流式] 错误:', data)
      }
    }
    fetchHistory()
  } catch (e: any) {
    streamOutput.value = `执行失败: ${e.message}`
    executionResult.value = {
      status: 'FAILED',
      output: e.message,
    }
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
/* 赛博朋克深色风格 */
.execute-page {
  animation: fadeInUp 0.4s var(--ease-default);
}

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
  text-shadow: 0 0 10px rgba(0, 240, 255, 0.5);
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

/* 毛玻璃卡片 */
.glass-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--duration-normal);
}

.glass-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-sm);
}

.card-label {
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: var(--color-primary-500);
  margin-bottom: var(--space-3);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.label-icon {
  font-size: 14px;
  color: var(--color-primary-500);
}

.task-input {
  border-radius: var(--radius-md) !important;
  border-color: var(--color-gray-300) !important;
  background: rgba(17, 26, 51, 0.6) !important;
  color: var(--color-gray-800) !important;
}

.task-input:focus {
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 0 3px rgba(0, 240, 255, 0.12), var(--glow-cyan) !important;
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
  background: rgba(0, 240, 255, 0.05);
  border-radius: var(--radius-md);
  border: 1px solid rgba(0, 240, 255, 0.1);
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

.tag-success {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
  box-shadow: 0 0 6px rgba(0, 255, 136, 0.2);
}

.tag-error {
  color: var(--color-error-500);
  background: rgba(255, 51, 102, 0.1);
  box-shadow: 0 0 6px rgba(255, 51, 102, 0.2);
}

.tag-running {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
  box-shadow: 0 0 6px rgba(0, 240, 255, 0.2);
  animation: pulse 2s ease-in-out infinite;
}

.tag-warning {
  color: var(--color-warning-500);
  background: rgba(255, 184, 0, 0.1);
  box-shadow: 0 0 6px rgba(255, 184, 0, 0.2);
}

.tag-default {
  color: var(--color-gray-600);
  background: rgba(42, 58, 92, 0.3);
}

.output-pre {
  font-size: var(--text-sm);
  font-family: var(--font-mono);
  max-height: 400px;
  overflow: auto;
  background: rgba(6, 11, 24, 0.8);
  color: var(--color-gray-700);
  padding: var(--space-4);
  border-radius: var(--radius-md);
  border: 1px solid var(--card-border);
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  margin: 0;
}

.stream-progress {
  margin-bottom: var(--space-4);
  padding: var(--space-3);
  background: rgba(0, 240, 255, 0.05);
  border-radius: var(--radius-md);
  border: 1px solid rgba(0, 240, 255, 0.1);
}

.progress-steps {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.progress-step {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-xs);
  color: var(--color-gray-600);
}

.step-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  background: rgba(0, 240, 255, 0.15);
  color: var(--color-primary-500);
  font-size: 10px;
  font-weight: var(--font-semibold);
}

.step-text {
  color: var(--color-gray-600);
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: var(--space-2) 0;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary-500);
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-8px); opacity: 1; }
}

.execute-sidebar {
  display: flex;
  flex-direction: column;
}

.history-table {
  font-size: var(--text-sm);
}

/* 响应式 */
@media (max-width: 768px) {
  .execute-layout {
    grid-template-columns: 1fr;
  }
}
</style>
