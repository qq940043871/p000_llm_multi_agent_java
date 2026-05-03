<template>
  <div class="execute-page">
    <div class="page-header">
      <a-button type="text" @click="router.back()" class="back-btn">
        <template #icon><ArrowLeftOutlined /></template>
        返回
      </a-button>
      <div>
        <h2 class="page-title">运行工作空间 · {{ workspace?.name || '' }}</h2>
        <p class="page-subtitle">在一个页面中查看协作拓扑、实时执行与 Trace 事件</p>
      </div>
    </div>

    <div class="execute-layout">
      <div class="left-panel glass-card">
        <div class="panel-title">
          <ApartmentOutlined class="title-icon" />
          工作空间协作方式
        </div>

        <div class="mode-chip">{{ modeLabel }}</div>
        <p class="mode-desc">{{ modeDescription }}</p>

        <div class="flow-graph">
          <div class="flow-node start">任务输入</div>
          <div class="flow-line" />
          <div class="flow-node hub">协调中枢</div>
          <div class="flow-row" v-if="bindingAgents.length">
            <div class="agent-node" v-for="agent in bindingAgents" :key="agent.agentId">
              <RobotOutlined />
              <span>{{ agent.agentName || `Agent-${agent.agentId}` }}</span>
              <small>{{ agent.role || 'specialist' }}</small>
            </div>
          </div>
          <div class="flow-empty" v-else>当前未绑定智能体，请先在工作空间中配置。</div>
          <div class="flow-line" />
          <div class="flow-node end">结果输出</div>
        </div>
      </div>

      <div class="center-panel glass-card">
        <div class="panel-title">
          <ThunderboltOutlined class="title-icon" />
          运行
        </div>

        <!-- 输出区域 - 上面 -->
        <div class="chat-output-area" ref="chatOutputArea">
          <!-- 空状态提示 -->
          <div class="empty-state" v-if="agentOutputs.length === 0 && !executing">
            <div class="empty-icon">🤖</div>
            <div class="empty-text">输入任务后，协作智能体将开始工作</div>
          </div>

          <div class="stream-block chat-stream">
            <!-- 用户输入消息历史 -->
            <div v-for="(userInput, idx) in userInputs" :key="idx" class="chat-message user-message">
              <div class="message-avatar">
                <UserOutlined />
              </div>
              <div class="message-content">
                <div class="message-text">{{ userInput.input }}</div>
              </div>
            </div>

            <!-- 执行元信息 -->
            <div class="result-meta" v-if="executionResult">
              <span class="meta-item">执行ID: <code>{{ executionResult.executionId }}</code></span>
              <span class="meta-item">线程: <code>{{ executionResult.threadId }}</code></span>
              <span class="meta-item">状态: <span class="zs-tag" :class="statusClass">{{ executionResult.status }}</span></span>
              <span class="meta-item">耗时: {{ executionResult.durationMs }} ms</span>
            </div>

            <!-- 进度步骤 -->
            <div class="progress-steps" v-if="progressSteps.length">
              <div v-for="(step, idx) in progressSteps" :key="idx" class="progress-step">
                <span class="step-index">{{ idx + 1 }}</span>
                <span class="step-title">{{ step.agentName || '协作引擎' }}</span>
                <span class="step-text">{{ step.status || step.mode || 'processing' }}</span>
              </div>
            </div>

            <!-- 智能体输出 -->
            <div class="agent-outputs">
              <div
                v-for="(agent, idx) in agentOutputs"
                :key="`agent-${idx}`"
                class="agent-output-block"
                :class="{ 'agent-active': agent.active }"
              >
                <div class="agent-output-header">
                  <RobotOutlined class="agent-icon" />
                  <span class="agent-name">{{ agent.agentName }}</span>
                  <span class="agent-status" :class="agent.active ? 'status-running' : 'status-done'">
                    {{ agent.active ? '执行中...' : '已完成' }}
                  </span>
                </div>
                <div class="agent-thinking" v-if="agent.thinking">
                  <div class="thinking-header">
                    <span class="thinking-icon">💭</span> 思考过程
                    <span class="thinking-dots">
                      <span></span><span></span><span></span>
                    </span>
                  </div>
                  <div class="thinking-content">{{ agent.thinking }}</div>
                </div>
                <!-- 工具调用 -->
                <div class="agent-tool-calls" v-if="agent.toolCalls && agent.toolCalls.length > 0">
                  <div class="tool-calls-header">
                    <span class="tool-icon">🔧</span> 工具调用 ({{ agent.toolCalls.length }})
                  </div>
                  <div class="tool-call-item" v-for="(tc, tcIdx) in agent.toolCalls" :key="`tool-${tcIdx}`">
                    <div class="tool-call-status" :class="`status-${tc.status}`">
                      {{ tc.status === 'pending' ? '调用中...' : tc.status === 'success' ? '✓ 成功' : '✗ 失败' }}
                    </div>
                    <div class="tool-call-name">{{ tc.toolName }}</div>
                    <div class="tool-call-args" v-if="tc.arguments">
                      <div class="tool-call-label">参数:</div>
                      <pre><code>{{ JSON.stringify(tc.arguments, null, 2) }}</code></pre>
                    </div>
                    <div class="tool-call-result" v-if="tc.status === 'success' && tc.result">
                      <div class="tool-call-label">结果:</div>
                      <pre><code>{{ typeof tc.result === 'string' ? tc.result : JSON.stringify(tc.result, null, 2) }}</code></pre>
                    </div>
                    <div class="tool-call-error" v-if="tc.status === 'error' && tc.error">
                      <div class="tool-call-label">错误:</div>
                      <span class="error-text">{{ tc.error }}</span>
                    </div>
                    <div class="tool-call-duration" v-if="tc.duration">
                      耗时: {{ tc.duration }}ms
                    </div>
                  </div>
                </div>
                <div class="agent-content" v-if="agent.output">
                  <div class="output-md">
                    <MarkdownRenderer :content="agent.output" />
                  </div>
                  <span v-if="agent.active" class="cursor-blink">▌</span>
                </div>
                <div class="agent-content agent-waiting" v-else-if="agent.active">
                  <span class="loading-dots"><span>.</span><span>.</span><span>.</span></span>
                </div>
                <div class="agent-hitl" v-if="agent.hitlPending">
                  <div class="hitl-header">
                    <ExclamationCircleOutlined style="color: #faad14; margin-right: 6px;" />
                    <span>需要人工审批</span>
                  </div>
                  <div class="hitl-tools" v-for="(tool, tIdx) in agent.hitlTools" :key="tIdx">
                    <div class="hitl-tool-name">{{ tool.name }}</div>
                    <div class="hitl-tool-args"><code>{{ tool.arguments }}</code></div>
                    <div class="hitl-tool-desc" v-if="tool.description">{{ tool.description }}</div>
                  </div>
                  <div class="hitl-actions">
                    <a-button type="primary" size="small" @click="handleHitlApproval(agent.hitlThreadId, 'approve')">
                      <template #icon><CheckOutlined /></template>
                      批准
                    </a-button>
                    <a-button size="small" danger @click="handleHitlApproval(agent.hitlThreadId, 'reject')">
                      <template #icon><CloseOutlined /></template>
                      拒绝
                    </a-button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区域 - 下面 -->
        <div class="chat-input-area">
          <a-textarea
            v-model:value="taskInput"
            :rows="3"
            placeholder="输入你的任务目标、约束和交付要求..."
            class="chat-input"
            @pressEnter="handleExecute"
          />
          <div class="input-actions">
            <a-button type="primary" :loading="executing" @click="handleExecute" :disabled="!taskInput.trim()">
              <template #icon><PlayCircleOutlined /></template>
              开始执行
            </a-button>
          </div>
        </div>
      </div>

      <div class="right-panel glass-card">
        <div class="panel-title">
          <NodeIndexOutlined class="title-icon" />
          Trace
        </div>

        <div class="trace-list">
          <div class="trace-item" v-for="(item, idx) in traceEvents" :key="`trace-${idx}`">
            <div class="trace-dot" />
            <div class="trace-content">
              <div class="trace-header">
                <strong>{{ item.title }}</strong>
                <span>{{ item.time }}</span>
              </div>
              <p>{{ item.desc }}</p>
            </div>
          </div>
          <div class="trace-empty" v-if="!traceEvents.length">执行后将展示关键协作事件。</div>
        </div>

        <div class="history-block">
          <div class="history-title">
            <ClockCircleOutlined />
            最近执行
          </div>
          <div class="history-item" v-for="record in history?.records || []" :key="record.id">
            <div>
              <strong>#{{ record.id }}</strong>
              <p>{{ formatDate(record.createdAt) }}</p>
            </div>
            <div class="history-right">
              <span class="zs-tag" :class="getStatusClass(record.executionStatus)">{{ record.executionStatus }}</span>
              <small>{{ record.durationMs }} ms</small>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useRequest } from 'vue-request'
import {
  ArrowLeftOutlined,
  ThunderboltOutlined,
  ApartmentOutlined,
  RobotOutlined,
  NodeIndexOutlined,
  ClockCircleOutlined,
  PlayCircleOutlined,
  ExclamationCircleOutlined,
  CheckOutlined,
  CloseOutlined,
  UserOutlined,
} from '@ant-design/icons-vue';
import { workspaceApi } from '@/api/workspace'
import type { Workspace, AgentBinding } from '@/api/types'
import MarkdownRenderer from '@/components/MarkdownRenderer.vue'
import { hitlApi } from '@/api/hitl'

const router = useRouter()
const route = useRoute()
const workspaceId = Number(route.params.id)
const workspace = ref<Workspace | null>(null)
const taskInput = ref('')
const executing = ref(false)
const executionResult = ref<any>(null)
const progressSteps = ref<any[]>([])
const traceEvents = ref<{ title: string; desc: string; time: string }[]>([])

interface AgentOutput {
  agentId: string | number
  agentName: string
  thinking: string
  output: string
  active: boolean
  hitlPending: boolean
  hitlThreadId: string
  hitlTools: { name: string; arguments: string; description: string }[]
  toolCalls: {
    toolName: string
    arguments: any
    result?: any
    error?: string
    duration?: number
    status: 'pending' | 'success' | 'error'
    startTime: Date
    endTime?: Date
  }[]
}
const agentOutputs = ref<AgentOutput[]>([])
const chatOutputArea = ref<HTMLElement | null>(null)

// 自动滚动到底部
const scrollToBottom = async () => {
  await nextTick()
  if (chatOutputArea.value) {
    chatOutputArea.value.scrollTop = chatOutputArea.value.scrollHeight
  }
}

// 监听输出变化，自动滚动
watch([agentOutputs, executing], () => {
  scrollToBottom()
}, { deep: true })

const { data: history, run: fetchHistory } = useRequest(
  () => workspaceApi.listExecutions(workspaceId, { page: 0, size: 8 }),
  { manual: false },
)

const bindingAgents = computed<AgentBinding[]>(() => {
  if (!workspace.value?.agentBindings) return []
  try {
    const parsed = JSON.parse(workspace.value.agentBindings)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
})

const modeLabel = computed(() => {
  const mode = (workspace.value?.mode || '').toUpperCase()
  const map: Record<string, string> = {
    SEQUENTIAL: '顺序协作',
    PARALLEL: '并行协作',
    ROUTING: '智能路由',
    LOOP: '循环增强',
    SUPERVISOR: '主管调度',
  }
  return map[mode] || mode || '未设置'
})

const modeDescription = computed(() => {
  const mode = (workspace.value?.mode || '').toUpperCase()
  const map: Record<string, string> = {
    SEQUENTIAL: '任务按照预设顺序在智能体之间接力，适合明确分工流水线。',
    PARALLEL: '多个智能体并发处理不同子问题，再统一汇总输出。',
    ROUTING: '根据任务内容自动选择最匹配的智能体来执行。',
    LOOP: '通过多轮迭代不断修正与优化中间结果。',
    SUPERVISOR: '由主管智能体拆分、分派并收敛最终答案。',
  }
  return map[mode] || '当前模式说明暂不可用。'
})

onMounted(async () => {
  workspace.value = await workspaceApi.getById(workspaceId)
})

const appendTrace = (title: string, desc: string) => {
  traceEvents.value.unshift({
    title,
    desc,
    time: new Date().toLocaleTimeString('zh-CN', { hour12: false }),
  })
  if (traceEvents.value.length > 24) {
    traceEvents.value = traceEvents.value.slice(0, 24)
  }
}

// 保存用户输入历史
const userInputs = ref<{ input: string; timestamp: number }[]>([])

const handleExecute = async () => {
  if (!taskInput.value.trim()) return

  // 保存当前输入
  userInputs.value.push({
    input: taskInput.value, timestamp: Date.now() })

  executing.value = true
  progressSteps.value = []
  executionResult.value = null
  traceEvents.value = []
  agentOutputs.value = []
  appendTrace('SYSTEM ENTRY', '任务进入协作执行流程')

  // 滚动到底部
  await scrollToBottom()

  try {
    for await (const { event, data } of workspaceApi.executeTaskStream({ workspaceId, input: taskInput.value })) {
      if (event === 'start') {
        appendTrace('WORKFLOW START', '工作流开始执行')
      } else if (event === 'progress') {
        try {
          const parsed = JSON.parse(data)
          progressSteps.value.push(parsed)
          appendTrace(
            parsed.agentName ? `AGENT ${parsed.agentName}` : 'PROGRESS',
            parsed.status || parsed.mode || '步骤推进中',
          )
        } catch {
          appendTrace('PROGRESS', data)
        }
      } else if (event === 'agent-start') {
        try {
          const parsed = JSON.parse(data)
          agentOutputs.value.forEach(a => a.active = false)
          const existing = agentOutputs.value.find(a => a.agentId === parsed.agentId && a.agentName === parsed.agentName)
          if (!existing) {
            agentOutputs.value.push({
              agentId: parsed.agentId,
              agentName: parsed.agentName,
              thinking: '',
              output: '',
              active: true,
              hitlPending: false,
              hitlThreadId: '',
              hitlTools: [],
              toolCalls: [],
            })
          } else {
            existing.active = true
          }
          appendTrace(`AGENT START`, `${parsed.agentName} 开始执行`)
        } catch {
          appendTrace('AGENT START', data)
        }
      } else if (event === 'thinking') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            agent.thinking = parsed.content
          }
          appendTrace(`THINKING ${parsed.agentName || ''}`, parsed.content)
        } catch {
          appendTrace('THINKING', data)
        }
      } else if (event === 'token') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            agent.output += parsed.token
          }
        } catch {
          // ignore parse errors for tokens
        }
      } else if (event === 'agent-end') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            agent.active = false
          }
          appendTrace(`AGENT END`, `${parsed.agentName} 执行完成`)
        } catch {
          appendTrace('AGENT END', data)
        }
      } else if (event === 'tool-call-start') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            agent.toolCalls.push({
              toolName: parsed.toolName,
              arguments: parsed.arguments,
              status: 'pending',
              startTime: new Date(),
            })
          }
          appendTrace(`TOOL CALL`, `${parsed.agentName} 开始调用工具: ${parsed.toolName}`)
        } catch {
          appendTrace('TOOL CALL', data)
        }
      } else if (event === 'tool-call-end') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            const toolCall = agent.toolCalls.find(tc => 
              tc.toolName === parsed.toolName && tc.status === 'pending'
            )
            if (toolCall) {
              toolCall.status = 'success'
              toolCall.result = parsed.result
              toolCall.duration = parsed.duration
              toolCall.endTime = new Date()
            }
          }
          appendTrace(`TOOL SUCCESS`, `${parsed.agentName} 工具调用完成: ${parsed.toolName} (${parsed.duration}ms)`)
        } catch {
          appendTrace('TOOL SUCCESS', data)
        }
      } else if (event === 'tool-call-error') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            const toolCall = agent.toolCalls.find(tc => 
              tc.toolName === parsed.toolName && tc.status === 'pending'
            )
            if (toolCall) {
              toolCall.status = 'error'
              toolCall.error = parsed.error
              toolCall.duration = parsed.duration
              toolCall.endTime = new Date()
            }
          }
          appendTrace(`TOOL ERROR`, `${parsed.agentName} 工具调用失败: ${parsed.toolName} - ${parsed.error}`)
        } catch {
          appendTrace('TOOL ERROR', data)
        }
      } else if (event === 'agent-output') {
        try {
          const parsed = JSON.parse(data)
          const existing = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (existing && !existing.output) {
            existing.output = parsed.output || ''
          } else if (!existing) {
            agentOutputs.value.push({
              agentId: parsed.agentId,
              agentName: parsed.agentName || 'Agent',
              thinking: '',
              output: parsed.output || '',
              active: false,
              hitlPending: false,
              hitlThreadId: '',
              hitlTools: [],
              toolCalls: [],
            })
          }
          appendTrace(`OUTPUT ${parsed.agentName || 'Agent'}`, '返回阶段性结果')
        } catch {
          appendTrace('AGENT OUTPUT', data)
        }
      } else if (event === 'hitl-interrupt') {
        try {
          const parsed = JSON.parse(data)
          const agent = agentOutputs.value.find(a => a.agentId === parsed.agentId)
          if (agent) {
            agent.active = false
            agent.hitlPending = true
            agent.hitlThreadId = parsed.threadId
            agent.hitlTools = parsed.toolFeedbacks || []
          }
          appendTrace('HITL INTERRUPT', `${parsed.agentName} 需要人工审批`)
        } catch {
          appendTrace('HITL INTERRUPT', data)
        }
      } else if (event === 'done') {
        try {
          const parsed = JSON.parse(data)
          executionResult.value = {
            executionId: parsed.executionId,
            threadId: parsed.threadId,
            status: 'SUCCESS',
            durationMs: parsed.durationMs,
            output: parsed.output,
          }
          appendTrace('RUN FINISHED', `执行完成，用时 ${parsed.durationMs} ms`)
        } catch {
          appendTrace('RUN FINISHED', '执行完成')
        }
      } else if (event === 'error') {
        appendTrace('ERROR', data)
        executionResult.value = { status: 'FAILED', output: data }
      }
    }
    fetchHistory()
  } catch (e: any) {
    executionResult.value = { status: 'FAILED', output: e.message }
    appendTrace('ERROR', e.message)
  } finally {
    executing.value = false
    agentOutputs.value.forEach(a => a.active = false)
  }
}

const statusClass = computed(() => getStatusClass(executionResult.value?.status || 'PENDING'))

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

const formatDate = (date?: string) => {
  if (!date) return '--'
  return new Date(date).toLocaleString('zh-CN', { hour12: false })
}

const handleHitlApproval = async (threadId: string, decision: string) => {
  try {
    const result = await hitlApi.approve({
      workspaceId: Number(workspaceId),
      threadId,
      decision,
    })
    const agent = agentOutputs.value.find(a => a.hitlThreadId === threadId)
    if (agent) {
      agent.hitlPending = false
      if (decision === 'approve') {
        agent.output += '\n\n✅ 已批准执行'
      } else {
        agent.output += '\n\n❌ 已拒绝执行'
      }
    }
    appendTrace('HITL APPROVAL', `审批决策: ${decision}`)
  } catch (e: any) {
    appendTrace('HITL ERROR', `审批失败: ${e.message}`)
  }
}
</script>

<style scoped>
.execute-page {
  animation: fadeInUp 0.35s var(--ease-default);
}

.page-header {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  margin-bottom: var(--space-5);
}

.back-btn {
  color: var(--color-gray-500) !important;
  padding: 0 !important;
}

.page-title {
  margin: 0;
  font-size: var(--text-xl);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.page-subtitle {
  margin: 4px 0 0;
  color: var(--color-gray-500);
  font-size: var(--text-sm);
}

.execute-layout {
  display: grid;
  grid-template-columns: 320px 1fr 340px;
  gap: var(--space-4);
  align-items: start;
  height: calc(100vh - 180px);
}

.glass-card {
  background: var(--card-bg);
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  min-height: 100%;
}

.left-panel, .right-panel {
  position: sticky;
  top: 20px;
  height: calc(100vh - 200px);
  overflow-y: auto;
  background: linear-gradient(135deg, rgba(10, 16, 32, 0.95) 0%, rgba(16, 24, 48, 0.95) 100%);
  border: 1px solid rgba(0, 240, 255, 0.15);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3), inset 0 1px 0 rgba(255, 255, 255, 0.05);
}

.center-panel {
  height: calc(100vh - 200px);
  overflow-y: hidden;
  overflow-x: hidden;
  background: linear-gradient(135deg, rgba(12, 18, 36, 0.98) 0%, rgba(18, 28, 52, 0.98) 100%);
  border: 1px solid rgba(0, 240, 255, 0.2);
  box-shadow: 0 4px 30px rgba(0, 0, 0, 0.4), inset 0 1px 0 rgba(255, 255, 255, 0.05);
  display: flex;
  flex-direction: column;
}

.left-panel::-webkit-scrollbar, .right-panel::-webkit-scrollbar, .center-panel::-webkit-scrollbar {
  width: 6px;
}

.left-panel::-webkit-scrollbar-track, .right-panel::-webkit-scrollbar-track, .center-panel::-webkit-scrollbar-track {
  background: rgba(0, 0, 0, 0.05);
  border-radius: 3px;
}

.left-panel::-webkit-scrollbar-thumb, .right-panel::-webkit-scrollbar-thumb, .center-panel::-webkit-scrollbar-thumb {
  background: rgba(0, 240, 255, 0.25);
  border-radius: 3px;
}

.left-panel::-webkit-scrollbar-thumb:hover, .right-panel::-webkit-scrollbar-thumb:hover, .center-panel::-webkit-scrollbar-thumb:hover {
  background: rgba(0, 240, 255, 0.4);
}

.panel-title {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: #e8f0ff;
  margin-bottom: var(--space-3);
}

.title-icon {
  color: #00f0ff;
}

.mode-chip {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  background: rgba(0, 240, 255, 0.15);
  color: #00f0ff;
  font-size: var(--text-xs);
  font-weight: var(--font-semibold);
  border: 1px solid rgba(0, 240, 255, 0.3);
}

.mode-desc {
  color: #a8b5d4;
  font-size: var(--text-xs);
  line-height: 1.6;
  margin: 10px 0 14px;
}

.flow-graph {
  border: 1px dashed rgba(0, 240, 255, 0.25);
  border-radius: var(--radius-md);
  padding: var(--space-3);
  background: rgba(0, 0, 0, 0.3);
}

.flow-node {
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 10px;
  text-align: center;
  padding: 8px;
  font-size: var(--text-xs);
  color: #d8e1f5;
  background: rgba(255, 255, 255, 0.05);
}

.flow-node.hub {
  background: rgba(0, 240, 255, 0.12);
  color: #00f0ff;
  font-weight: var(--font-semibold);
  border-color: rgba(0, 240, 255, 0.3);
}

.flow-line {
  width: 2px;
  height: 20px;
  background: rgba(0, 240, 255, 0.3);
  margin: 8px auto;
}

.flow-row {
  display: grid;
  grid-template-columns: 1fr;
  gap: 8px;
}

.agent-node {
  border: 1px solid rgba(0, 240, 255, 0.2);
  border-radius: 10px;
  padding: 8px;
  display: grid;
  grid-template-columns: 18px 1fr;
  align-items: center;
  gap: 8px;
  background: rgba(0, 0, 0, 0.15);
}

.agent-node span {
  font-size: var(--text-xs);
  font-weight: var(--font-medium);
  color: #d8e1f5;
}

.agent-node small {
  grid-column: 2 / 3;
  color: #8fa4d6;
  font-size: 11px;
}

.flow-empty {
  color: #6b7d9f;
  font-size: var(--text-xs);
  padding: 8px 0;
}

.task-input {
  border-radius: var(--radius-md) !important;
}

.input-actions {
  margin-top: var(--space-3);
}

.stream-block {
  margin-top: var(--space-4);
}

.result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  margin-bottom: var(--space-3);
  padding: var(--space-2) var(--space-3);
  background: rgba(0, 240, 255, 0.06);
  border: 1px solid rgba(0, 240, 255, 0.15);
  border-radius: var(--radius-md);
}

.meta-item {
  font-size: var(--text-xs);
  color: var(--color-gray-600);
}

.progress-steps {
  display: grid;
  gap: 8px;
  margin-bottom: var(--space-3);
}

.progress-step {
  display: grid;
  grid-template-columns: 24px 1fr auto;
  align-items: center;
  gap: 8px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid var(--card-border);
  border-radius: var(--radius-sm);
  padding: 6px 8px;
}

.step-index {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  text-align: center;
  line-height: 20px;
  font-size: 11px;
  background: rgba(0, 240, 255, 0.15);
  color: var(--color-primary-500);
}

.step-title {
  font-size: var(--text-xs);
  color: var(--color-gray-700);
  font-weight: var(--font-medium);
}

.step-text {
  font-size: 11px;
  color: var(--color-gray-500);
}

.output-pre {
  margin: 0;
  max-height: 460px;
  overflow: auto;
  background: rgba(6, 11, 24, 0.95);
  color: #d8e1f5;
  border-radius: var(--radius-md);
  padding: var(--space-3);
  font-size: var(--text-xs);
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.agent-outputs {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.agent-output-block {
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  overflow: hidden;
  transition: border-color 0.3s ease, box-shadow 0.3s ease;
}

.agent-output-block.agent-active {
  border-color: var(--color-primary-500);
  box-shadow: 0 0 12px rgba(0, 240, 255, 0.15);
}

.agent-output-header {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 10px 14px;
  background: rgba(0, 240, 255, 0.04);
  border-bottom: 1px solid var(--card-border);
}

.agent-icon {
  color: var(--color-primary-500);
  font-size: 16px;
}

.agent-name {
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  flex: 1;
}

.agent-status {
  font-size: 11px;
  font-weight: var(--font-semibold);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
}

.status-running {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
  animation: pulse-status 1.5s ease-in-out infinite;
}

.status-done {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
}

@keyframes pulse-status {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

.agent-thinking {
  padding: 10px 14px;
  background: rgba(255, 184, 0, 0.04);
  border-bottom: 1px solid var(--card-border);
}

.thinking-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-xs);
  font-weight: var(--font-semibold);
  color: var(--color-warning-500);
  margin-bottom: 6px;
}

.thinking-icon {
  font-size: 14px;
}

.thinking-dots {
  margin-left: auto;
  display: inline-flex;
  gap: 4px;
}

.thinking-dots span {
  width: 6px;
  height: 6px;
  background: var(--color-warning-500);
  border-radius: 50%;
  animation: thinking-dots 1.4s infinite ease-in-out both;
}

.thinking-dots span:nth-child(1) {
  animation-delay: -0.32s;
}

.thinking-dots span:nth-child(2) {
  animation-delay: -0.16s;
}

@keyframes thinking-dots {
  0%, 80%, 100% {
    transform: scale(0);
    opacity: 0.5;
  }
  40% {
    transform: scale(1);
    opacity: 1;
  }
}

.thinking-content {
  font-size: var(--text-xs);
  color: var(--color-gray-600);
  line-height: 1.6;
  padding: 8px 12px;
  background: rgba(255, 255, 255, 0.5);
  border-radius: var(--radius-sm);
  border-left: 3px solid var(--color-warning-500);
  min-height: 20px;
  transition: all 0.3s ease;
}

.agent-tool-calls {
  padding: 10px 14px;
  background: rgba(0, 170, 255, 0.03);
  border-bottom: 1px solid var(--card-border);
}

.tool-calls-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-xs);
  font-weight: var(--font-semibold);
  color: #1890ff;
  margin-bottom: 10px;
}

.tool-icon {
  font-size: 14px;
}

.tool-call-item {
  border: 1px solid rgba(0, 170, 255, 0.15);
  border-radius: 8px;
  padding: 10px;
  margin-bottom: 8px;
  background: rgba(0, 0, 0, 0.05);
}

.tool-call-item:last-child {
  margin-bottom: 0;
}

.tool-call-status {
  font-size: 11px;
  font-weight: 600;
  margin-bottom: 4px;
  padding: 2px 8px;
  border-radius: 4px;
  display: inline-block;
}

.tool-call-status.status-pending {
  color: #faad14;
  background: rgba(250, 173, 20, 0.1);
  animation: pulse-status 1.5s ease-in-out infinite;
}

.tool-call-status.status-success {
  color: #52c41a;
  background: rgba(82, 196, 26, 0.1);
}

.tool-call-status.status-error {
  color: #ff4d4f;
  background: rgba(255, 77, 79, 0.1);
}

.tool-call-name {
  font-size: 12px;
  font-weight: 600;
  color: #1890ff;
  margin-bottom: 6px;
}

.tool-call-label {
  font-size: 11px;
  font-weight: 500;
  color: var(--color-gray-500);
  margin-bottom: 4px;
}

.tool-call-args pre,
.tool-call-result pre {
  background: rgba(6, 11, 24, 0.9);
  border-radius: 6px;
  padding: 8px;
  margin: 0;
  overflow-x: auto;
  font-size: 11px;
  color: #d8e1f5;
  border: 1px solid rgba(0, 170, 255, 0.1);
}

.tool-call-args code,
.tool-call-result code {
  font-family: 'Consolas', 'Monaco', monospace;
}

.tool-call-error {
  font-size: 11px;
}

.tool-call-error .error-text {
  color: #ff4d4f;
  background: rgba(255, 77, 79, 0.05);
  padding: 6px 10px;
  border-radius: 4px;
  display: block;
}

.tool-call-duration {
  font-size: 11px;
  color: var(--color-gray-400);
  margin-top: 4px;
}

.agent-content {
  position: relative;
  padding: 0;
}

.agent-content .output-pre {
  border-radius: 0;
  max-height: none;
  border: none;
}

.agent-content .output-md {
  background: rgba(6, 11, 24, 0.95);
  padding: var(--space-3);
  min-height: 40px;
}

.agent-hitl {
  margin-top: 8px;
  padding: 12px;
  background: rgba(250, 173, 20, 0.06);
  border: 1px solid rgba(250, 173, 20, 0.2);
  border-radius: 8px;
}

.hitl-header {
  display: flex;
  align-items: center;
  font-weight: 600;
  font-size: 13px;
  margin-bottom: 8px;
  color: #faad14;
}

.hitl-tools {
  padding: 8px;
  margin-bottom: 6px;
  background: rgba(0, 0, 0, 0.2);
  border-radius: 4px;
}

.hitl-tool-name {
  font-weight: 600;
  color: #00f0ff;
  font-size: 12px;
  margin-bottom: 4px;
}

.hitl-tool-args {
  font-size: 11px;
  color: rgba(216, 225, 245, 0.7);
  word-break: break-all;
}

.hitl-tool-args code {
  background: rgba(0, 240, 255, 0.08);
  color: rgba(216, 225, 245, 0.85);
  padding: 1px 4px;
  border-radius: 2px;
  font-size: 11px;
}

.hitl-tool-desc {
  font-size: 11px;
  color: rgba(216, 225, 245, 0.5);
  margin-top: 4px;
}

.hitl-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.agent-waiting {
  padding: 14px;
  text-align: center;
}

.loading-dots {
  font-size: 24px;
  color: var(--color-primary-500);
  letter-spacing: 4px;
}

.loading-dots span {
  animation: dot-blink 1.4s ease-in-out infinite;
}

.loading-dots span:nth-child(2) {
  animation-delay: 0.2s;
}

.loading-dots span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes dot-blink {
  0%, 80%, 100% { opacity: 0.2; }
  40% { opacity: 1; }
}

.cursor-blink {
  color: var(--color-primary-500);
  font-weight: bold;
  animation: blink-cursor 0.8s step-end infinite;
  position: absolute;
  bottom: 12px;
  right: 14px;
  font-size: 16px;
}

@keyframes blink-cursor {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

.trace-list {
  max-height: 420px;
  overflow: auto;
  padding-right: 4px;
}

.trace-item {
  display: grid;
  grid-template-columns: 12px 1fr;
  gap: 8px;
  margin-bottom: 10px;
}

.trace-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary-500);
  margin-top: 6px;
}

.trace-content {
  border: 1px solid rgba(0, 240, 255, 0.2);
  background: rgba(0, 0, 0, 0.25);
  border-radius: var(--radius-sm);
  padding: 8px;
}

.trace-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--text-xs);
  color: #d8e1f5;
}

.trace-header strong {
  color: #00f0ff;
}

.trace-header span {
  color: #8fa4d6;
}

.trace-content p {
  margin: 6px 0 0;
  color: #a8b5d4;
  font-size: var(--text-xs);
}

.trace-empty {
  color: #6b7d9f;
  font-size: var(--text-xs);
}

.history-block {
  margin-top: var(--space-4);
  border-top: 1px solid rgba(0, 240, 255, 0.15);
  padding-top: var(--space-3);
}

.history-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-sm);
  font-weight: var(--font-medium);
  margin-bottom: var(--space-2);
  color: #e8f0ff;
}

.history-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border: 1px solid rgba(0, 240, 255, 0.15);
  border-radius: var(--radius-sm);
  padding: 8px;
  margin-bottom: 8px;
  background: rgba(0, 0, 0, 0.2);
}

.history-item p {
  margin: 2px 0 0;
  font-size: 11px;
  color: #8fa4d6;
}

.history-item strong {
  color: #d8e1f5;
}

.history-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 4px;
}

.zs-tag {
  display: inline-flex;
  align-items: center;
  font-size: 11px;
  font-weight: var(--font-semibold);
  padding: 2px 8px;
  border-radius: var(--radius-sm);
}

.tag-success {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
}

.tag-error {
  color: var(--color-error-500);
  background: rgba(255, 51, 102, 0.1);
}

.tag-running {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
}

.tag-warning {
  color: var(--color-warning-500);
  background: rgba(255, 184, 0, 0.1);
}

.tag-default {
  color: var(--color-gray-600);
  background: rgba(42, 58, 92, 0.16);
}

@media (max-width: 1280px) {
  .execute-layout {
    grid-template-columns: 1fr;
  }
}

/* 聊天输出区域 */
.chat-output-area {
  flex: 1;
  overflow-y: auto;
  overflow-x: hidden;
  padding: var(--space-3);
  display: flex;
  flex-direction: column;
}

/* 空状态提示 */
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 60px 20px;
  text-align: center;
  flex: 1;
}

.empty-icon {
  font-size: 48px;
  margin-bottom: 16px;
  opacity: 0.6;
}

.empty-text {
  font-size: var(--text-sm);
  color: #8fa4d6;
}

/* 聊天流 */
.chat-stream {
  margin-top: 0;
}

/* 聊天消息 */
.chat-message {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
}

.user-message {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  background: rgba(0, 240, 255, 0.15);
  color: #00f0ff;
  font-size: 18px;
}

.message-content {
  max-width: 70%;
}

.message-text {
  background: rgba(0, 240, 255, 0.1);
  color: #d8e1f5;
  padding: 12px 16px;
  border-radius: 16px;
  font-size: var(--text-sm);
  line-height: 1.6;
  border: 1px solid rgba(0, 240, 255, 0.2);
  word-break: break-word;
}

.user-message .message-text {
  background: rgba(66, 165, 245, 0.15);
  border-color: rgba(66, 165, 245, 0.3);
  color: #e3f2fd;
}

/* 聊天输入区域 */
.chat-input-area {
  border-top: 1px solid rgba(0, 240, 255, 0.15);
  padding: var(--space-4);
  background: rgba(6, 11, 24, 0.6);
}

.chat-input {
  border-radius: var(--radius-md) !important;
  background: rgba(0, 0, 0, 0.2) !important;
  border-color: rgba(0, 240, 255, 0.2) !important;
  color: #d8e1f5 !important;
}

.chat-input:focus {
  border-color: rgba(0, 240, 255, 0.4) !important;
  box-shadow: 0 0 0 2px rgba(0, 240, 255, 0.1) !important;
}
</style>
