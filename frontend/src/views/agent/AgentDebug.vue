<template>
  <div class="debug-page">
    <!-- 页面头部 -->
    <div class="debug-header">
      <div class="header-left">
        <a-button type="text" @click="router.back()" class="back-btn">
          <template #icon><ArrowLeftOutlined /></template>
        </a-button>
        <div class="agent-brief">
          <div class="brief-avatar" :style="{ background: getGradient(agent?.id || 0) }">
            <RobotOutlined style="color: white; font-size: 16px" />
          </div>
          <div>
            <div class="brief-name">{{ agent?.name || '加载中...' }}</div>
            <div class="brief-status">
              <span class="status-dot" :class="agent?.status === 'ENABLED' ? 'active' : 'inactive'"></span>
              {{ agent?.status === 'ENABLED' ? '在线' : '离线' }}
            </div>
          </div>
        </div>
      </div>
      <div class="header-right">
        <a-tooltip title="清除对话">
          <a-button type="text" size="small" @click="handleClear">
            <template #icon><ClearOutlined /></template>
          </a-button>
        </a-tooltip>
      </div>
    </div>

    <!-- 主体区域 -->
    <div class="debug-body">
      <!-- 对话区域 -->
      <div class="chat-area">
        <div class="chat-messages" ref="messagesRef">
          <!-- 空状态 -->
          <div v-if="!messages.length" class="chat-empty">
            <div class="empty-icon">
              <RobotOutlined />
            </div>
            <h3 class="empty-title">开始对话</h3>
            <p class="empty-desc">向 {{ agent?.name || '智能体' }} 发送消息进行调试</p>
            <div class="empty-suggestions">
              <button
                v-for="(s, i) in suggestions"
                :key="i"
                class="suggestion-btn"
                @click="handleSuggestion(s)"
              >
                {{ s }}
              </button>
            </div>
          </div>

          <!-- 消息列表 -->
          <div v-for="msg in messages" :key="msg.id" :class="['chat-message', `msg-${msg.messageType.toLowerCase()}`]">
            <!-- 用户消息 -->
            <template v-if="msg.messageType === 'USER'">
              <div class="msg-bubble user-bubble">
                <div class="msg-content">{{ msg.content }}</div>
                <div class="msg-time">{{ formatMsgTime(msg.createdAt) }}</div>
              </div>
            </template>

            <!-- 智能体回复 -->
            <template v-else-if="msg.messageType === 'ASSISTANT'">
              <div class="msg-avatar assistant-avatar">
                <RobotOutlined />
              </div>
              <div class="msg-bubble assistant-bubble">
                <!-- 思考过程 -->
                <div v-if="msg.thinking" class="msg-thinking">
                  <div class="thinking-header" @click="toggleThinking(msg.id)">
                    <BulbOutlined />
                    <span>思考过程</span>
                    <UpOutlined v-if="expandedThinking.has(msg.id)" />
                    <DownOutlined v-else />
                  </div>
                  <div v-show="expandedThinking.has(msg.id)" class="thinking-content">
                    <pre>{{ msg.thinking }}</pre>
                  </div>
                </div>
                <!-- 工具调用 -->
                <div v-if="msg.toolCalls && msg.toolCalls !== '[]'" class="msg-tool-calls">
                  <div class="tool-call-header" @click="toggleToolCalls(msg.id)">
                    <ToolOutlined />
                    <span>工具调用</span>
                    <UpOutlined v-if="expandedTools.has(msg.id)" />
                    <DownOutlined v-else />
                  </div>
                  <div v-show="expandedTools.has(msg.id)" class="tool-call-content">
                    <pre>{{ formatJson(msg.toolCalls) }}</pre>
                  </div>
                </div>
                <!-- 回复内容 -->
                <div class="msg-content">{{ msg.content }}</div>
                <div class="msg-meta">
                  <span class="msg-time">{{ formatMsgTime(msg.createdAt) }}</span>
                  <span v-if="msg.latencyMs" class="msg-latency">{{ msg.latencyMs }}ms</span>
                </div>
              </div>
            </template>

            <!-- 系统消息 -->
            <template v-else-if="msg.messageType === 'SYSTEM'">
              <div class="msg-bubble system-bubble">
                <WarningOutlined class="system-icon" />
                <span>{{ msg.content }}</span>
              </div>
            </template>
          </div>

          <!-- 加载中 -->
          <div v-if="sending" class="chat-message msg-assistant">
            <div class="msg-avatar assistant-avatar">
              <RobotOutlined />
            </div>
            <div class="msg-bubble assistant-bubble">
              <div class="typing-indicator">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        </div>

        <!-- 输入区域 -->
        <div class="chat-input-area">
          <div class="input-wrapper">
            <a-textarea
              v-model:value="inputText"
              :auto-size="{ minRows: 1, maxRows: 4 }"
              placeholder="输入消息进行调试..."
              @press-enter="handleSend"
              class="chat-input"
            />
            <a-button
              type="primary"
              shape="circle"
              :disabled="!inputText.trim() || sending"
              :loading="sending"
              @click="handleSend"
              class="send-btn"
            >
              <template #icon><SendOutlined /></template>
            </a-button>
          </div>
          <div class="input-hint">按 Enter 发送，Shift+Enter 换行</div>
        </div>
      </div>

      <!-- 右侧信息面板 -->
      <div class="info-panel">
        <!-- 智能体信息 -->
        <div class="panel-section">
          <h4 class="panel-title">智能体信息</h4>
          <div class="info-list">
            <div class="info-item">
              <span class="info-label">模型</span>
              <span class="info-value">{{ agent?.modelName || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">提供商</span>
              <span class="info-value">{{ providerLabel }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">温度</span>
              <span class="info-value">{{ agent?.temperature ?? '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最大Token</span>
              <span class="info-value">{{ agent?.maxTokens ?? '-' }}</span>
            </div>
          </div>
        </div>

        <!-- 执行信息 -->
        <div class="panel-section" v-if="executionLog">
          <h4 class="panel-title">执行信息</h4>
          <div class="info-list">
            <div class="info-item">
              <span class="info-label">Thread</span>
              <span class="info-value mono">{{ executionLog.threadId?.substring(0, 12) }}...</span>
            </div>
            <div class="info-item">
              <span class="info-label">耗时</span>
              <span class="info-value">{{ executionLog.latencyMs }}ms</span>
            </div>
          </div>
        </div>

        <!-- 调用链路 -->
        <div class="panel-section" v-if="executionLog">
          <h4 class="panel-title">调用链路</h4>
          <div class="chain-steps">
            <div class="chain-step">
              <div class="step-dot active"></div>
              <div class="step-content">
                <div class="step-label">用户输入</div>
              </div>
            </div>
            <div class="chain-step" v-if="executionLog.thinking">
              <div class="step-dot thinking"></div>
              <div class="step-content">
                <div class="step-label">推理思考</div>
              </div>
            </div>
            <div class="chain-step" v-if="executionLog.toolCalls && executionLog.toolCalls !== '[]'">
              <div class="step-dot tool"></div>
              <div class="step-content">
                <div class="step-label">工具调用</div>
              </div>
            </div>
            <div class="chain-step">
              <div class="step-dot result"></div>
              <div class="step-content">
                <div class="step-label">输出结果</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  ArrowLeftOutlined,
  RobotOutlined,
  ClearOutlined,
  SendOutlined,
  BulbOutlined,
  ToolOutlined,
  WarningOutlined,
  UpOutlined,
  DownOutlined,
} from '@ant-design/icons-vue'
import { agentApi } from '@/api/agent'
import type { Agent, ChatMessage } from '@/api/types'

const router = useRouter()
const route = useRoute()
const agent = ref<Agent | null>(null)
const messages = ref<ChatMessage[]>([])
const inputText = ref('')
const sending = ref(false)
const threadId = ref('')
const messagesRef = ref<HTMLElement>()
const executionLog = ref<any>(null)
const expandedThinking = reactive(new Set<number>())
const expandedTools = reactive(new Set<number>())

const suggestions = [
  '你好，请介绍一下你自己',
  '帮我分析一段代码',
  '生成一个简单的函数',
]

const gradients = [
  'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)',
  'linear-gradient(135deg, #D946EF 0%, #7B3FC0 100%)',
  'linear-gradient(135deg, #00FF88 0%, #00AA55 100%)',
  'linear-gradient(135deg, #FF6B2B 0%, #CC4400 100%)',
  'linear-gradient(135deg, #FFB800 0%, #CC8800 100%)',
]

const getGradient = (id: number) => gradients[(id || 0) % gradients.length]

const providerLabel = (() => {
  const map: Record<string, string> = {
    VOLCENGINE_CODING_PLAN: '火山引擎',
    XIAOMI_CODING_PLAN: '小米CP',
  }
  return map[agent.value?.provider || ''] || agent.value?.provider || '-'
})()

onMounted(async () => {
  const id = Number(route.params.id)
  agent.value = await agentApi.getById(id)
})

const toggleThinking = (msgId: number) => {
  if (expandedThinking.has(msgId)) expandedThinking.delete(msgId)
  else expandedThinking.add(msgId)
}

const toggleToolCalls = (msgId: number) => {
  if (expandedTools.has(msgId)) expandedTools.delete(msgId)
  else expandedTools.add(msgId)
}

const handleSend = async (e?: any) => {
  if (e?.shiftKey) return
  e?.preventDefault?.()
  if (!inputText.value.trim() || sending.value) return

  const input = inputText.value
  inputText.value = ''
  sending.value = true

  messages.value.push({
    id: Date.now(),
    threadId: threadId.value,
    agentId: agent.value?.id || 0,
    messageType: 'USER',
    content: input,
    createdAt: new Date().toISOString(),
  } as ChatMessage)

  await nextTick()
  scrollToBottom()

  try {
    const result = await agentApi.run(agent.value!.id, input, threadId.value || undefined)
    threadId.value = result.threadId
    executionLog.value = result

    messages.value.push({
      id: Date.now() + 1,
      threadId: result.threadId,
      agentId: agent.value!.id,
      messageType: 'ASSISTANT',
      content: result.output || '',
      toolCalls: result.toolCalls || '',
      thinking: result.thinking || '',
      latencyMs: result.latencyMs,
      createdAt: new Date().toISOString(),
    } as ChatMessage)
  } catch (e: any) {
    messages.value.push({
      id: Date.now() + 2,
      threadId: threadId.value,
      agentId: agent.value?.id || 0,
      messageType: 'SYSTEM',
      content: '执行失败: ' + (e.message || '未知错误'),
      createdAt: new Date().toISOString(),
    } as ChatMessage)
  } finally {
    sending.value = false
    await nextTick()
    scrollToBottom()
  }
}

const handleSuggestion = (text: string) => {
  inputText.value = text
  handleSend()
}

const handleClear = () => {
  messages.value = []
  executionLog.value = null
  threadId.value = ''
}

const scrollToBottom = () => {
  if (messagesRef.value) {
    messagesRef.value.scrollTop = messagesRef.value.scrollHeight
  }
}

const formatMsgTime = (t: string) => {
  if (!t) return ''
  const d = new Date(t)
  return d.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const formatJson = (str: string) => {
  try { return JSON.stringify(JSON.parse(str), null, 2) } catch { return str }
}
</script>

<style scoped>
.debug-page {
  display: flex;
  flex-direction: column;
  height: calc(100vh - var(--header-height) - var(--space-6) * 2);
  margin: calc(var(--space-6) * -1);
  background: var(--bg-base);
  border-radius: var(--radius-lg);
  border: 1px solid var(--card-border);
  overflow: hidden;
}

/* 头部 */
.debug-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 20px;
  border-bottom: 1px solid var(--card-border);
  background: var(--glass-bg);
  backdrop-filter: blur(var(--glass-blur));
  flex-shrink: 0;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.back-btn {
  color: var(--color-gray-500) !important;
}

.back-btn:hover {
  color: var(--color-primary-500) !important;
}

.agent-brief {
  display: flex;
  align-items: center;
  gap: 10px;
}

.brief-avatar {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
}

.brief-name {
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  line-height: 1.2;
}

.brief-status {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-xs);
  color: var(--color-gray-500);
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radius-full);
  display: inline-block;
}

.status-dot.active {
  background: var(--color-success-500);
  box-shadow: 0 0 6px rgba(0, 255, 136, 0.5);
}

.status-dot.inactive {
  background: var(--color-gray-400);
}

/* 主体 */
.debug-body {
  flex: 1;
  display: flex;
  min-height: 0;
}

/* 对话区域 */
.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
  border-right: 1px solid var(--card-border);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
}

/* 空状态 */
.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  padding: 40px 20px;
}

.empty-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-lg);
  background: rgba(0, 240, 255, 0.1);
  border: 1px solid rgba(0, 240, 255, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: var(--color-primary-500);
  margin-bottom: 16px;
  box-shadow: var(--glow-cyan);
}

.empty-title {
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  margin: 0 0 8px;
}

.empty-desc {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin: 0 0 20px;
}

.empty-suggestions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  max-width: 360px;
}

.suggestion-btn {
  padding: 10px 16px;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  background: var(--card-bg);
  cursor: pointer;
  font-size: var(--text-sm);
  color: var(--color-gray-600);
  text-align: left;
  transition: all var(--duration-fast);
  backdrop-filter: blur(8px);
}

.suggestion-btn:hover {
  border-color: var(--color-primary-500);
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.05);
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.15);
}

/* 消息 */
.chat-message {
  margin-bottom: 16px;
  display: flex;
  gap: 10px;
  animation: fadeInUp 0.3s var(--ease-default);
}

.msg-user {
  justify-content: flex-end;
}

.msg-assistant {
  align-items: flex-start;
}

.msg-system {
  justify-content: center;
}

.msg-avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-size: 14px;
}

.assistant-avatar {
  background: linear-gradient(135deg, var(--color-primary-500), var(--color-accent-500));
  color: white;
  box-shadow: 0 0 10px rgba(0, 240, 255, 0.3);
}

.msg-bubble {
  max-width: 70%;
  min-width: 60px;
}

.user-bubble {
  background: linear-gradient(135deg, var(--color-primary-500) 0%, var(--color-accent-400) 100%);
  color: white;
  padding: 10px 14px;
  border-radius: var(--radius-lg) var(--radius-lg) 4px var(--radius-lg);
  box-shadow: 0 0 15px rgba(0, 240, 255, 0.2);
}

.assistant-bubble {
  background: var(--card-bg);
  border: 1px solid var(--card-border);
  padding: 12px 14px;
  border-radius: var(--radius-lg) var(--radius-lg) var(--radius-lg) 4px;
  backdrop-filter: blur(8px);
}

.system-bubble {
  background: rgba(255, 51, 102, 0.1);
  border: 1px solid rgba(255, 51, 102, 0.2);
  color: var(--color-error-500);
  padding: 8px 14px;
  border-radius: var(--radius-full);
  font-size: var(--text-sm);
  display: flex;
  align-items: center;
  gap: 6px;
  max-width: 90%;
}

.system-icon {
  color: var(--color-error-500);
}

.msg-content {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
  font-size: var(--text-base);
}

.user-bubble .msg-content {
  color: white;
}

.msg-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
}

.msg-time {
  font-size: var(--text-xs);
  color: var(--color-gray-400);
}

.user-bubble .msg-time {
  color: rgba(255, 255, 255, 0.7);
}

.msg-latency {
  font-size: var(--text-xs);
  color: var(--color-accent-500);
  background: rgba(217, 70, 239, 0.1);
  padding: 1px 6px;
  border-radius: var(--radius-sm);
  font-family: var(--font-mono);
}

/* 思考/工具折叠 */
.msg-thinking,
.msg-tool-calls {
  margin-bottom: 10px;
  border: 1px solid var(--card-border);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.thinking-header,
.tool-call-header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  background: rgba(0, 240, 255, 0.05);
  font-size: var(--text-xs);
  font-weight: var(--font-semibold);
  color: var(--color-gray-500);
  cursor: pointer;
  transition: background var(--duration-fast);
}

.thinking-header:hover,
.tool-call-header:hover {
  background: rgba(0, 240, 255, 0.1);
}

.thinking-content,
.tool-call-content {
  padding: 12px;
  background: rgba(0, 0, 0, 0.2);
}

.thinking-content pre,
.tool-call-content pre {
  font-size: var(--text-xs);
  font-family: var(--font-mono);
  margin: 0;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--color-gray-500);
  line-height: 1.5;
}

/* 打字动画 */
.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 4px 0;
}

.typing-indicator span {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--color-primary-500);
  animation: typingBounce 1.4s ease-in-out infinite;
  box-shadow: 0 0 6px rgba(0, 240, 255, 0.4);
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typingBounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* 输入区域 */
.chat-input-area {
  padding: 16px 20px;
  border-top: 1px solid var(--card-border);
  background: var(--glass-bg);
  backdrop-filter: blur(var(--glass-blur));
  flex-shrink: 0;
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  background: var(--bg-elevated);
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: 8px 8px 8px 14px;
  transition: all var(--duration-fast);
}

.input-wrapper:focus-within {
  border-color: var(--color-primary-500);
  box-shadow: 0 0 0 3px rgba(0, 240, 255, 0.1), var(--glow-cyan);
}

.chat-input {
  flex: 1;
  border: none !important;
  box-shadow: none !important;
  background: transparent !important;
  padding: 0 !important;
  resize: none !important;
  font-size: var(--text-base) !important;
  color: var(--color-gray-800) !important;
}

.chat-input:focus {
  box-shadow: none !important;
}

.send-btn {
  flex-shrink: 0;
  width: 36px;
  height: 36px;
}

.input-hint {
  font-size: var(--text-xs);
  color: var(--color-gray-400);
  margin-top: 6px;
  padding-left: 6px;
}

/* 右侧信息面板 */
.info-panel {
  width: 280px;
  flex-shrink: 0;
  overflow-y: auto;
  padding: 16px;
  background: var(--bg-surface);
}

.panel-section {
  margin-bottom: 20px;
}

.panel-title {
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: var(--color-primary-500);
  margin: 0 0 12px;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.info-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: var(--text-sm);
}

.info-label {
  color: var(--color-gray-500);
}

.info-value {
  color: var(--color-gray-700);
  font-weight: var(--font-medium);
}

.info-value.mono {
  font-family: var(--font-mono);
  font-size: var(--text-xs);
}

/* 调用链路 */
.chain-steps {
  display: flex;
  flex-direction: column;
  gap: 0;
}

.chain-step {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  padding: 8px 0;
  position: relative;
}

.chain-step:not(:last-child)::after {
  content: '';
  position: absolute;
  left: 6px;
  top: 24px;
  bottom: -8px;
  width: 2px;
  background: var(--color-gray-300);
}

.step-dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 2px;
}

.step-dot.active {
  background: var(--color-primary-500);
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.5);
}

.step-dot.thinking {
  background: var(--color-accent-500);
  box-shadow: 0 0 8px rgba(217, 70, 239, 0.5);
}

.step-dot.tool {
  background: var(--color-warning-500);
  box-shadow: 0 0 8px rgba(255, 184, 0, 0.5);
}

.step-dot.result {
  background: var(--color-success-500);
  box-shadow: 0 0 8px rgba(0, 255, 136, 0.5);
}

.step-label {
  font-size: var(--text-sm);
  color: var(--color-gray-600);
  font-weight: var(--font-medium);
}

/* 响应式 */
@media (max-width: 768px) {
  .info-panel {
    display: none;
  }

  .debug-page {
    height: calc(100vh - var(--space-6) * 2);
    border-radius: 0;
    border: none;
  }
}
</style>
