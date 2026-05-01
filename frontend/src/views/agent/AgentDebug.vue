<template>
  <div class="debug-page">
    <div class="page-header">
      <a-button type="text" @click="router.back()" class="back-btn">
        <template #icon><ArrowLeftOutlined /></template>
        返回
      </a-button>
      <h2 class="page-title">调试 · {{ agent?.name || '' }}</h2>
    </div>

    <div class="debug-layout">
      <!-- 左侧：对话区 -->
      <div class="chat-panel glass-card">
        <div class="card-label">
          <MessageOutlined class="label-icon" />
          对话测试
        </div>

        <div class="messages-area" ref="messagesRef">
          <div v-if="!messages.length" class="empty-chat">
            <RobotOutlined class="empty-icon" />
            <p>发送消息开始测试</p>
          </div>
          <div v-for="(msg, idx) in messages" :key="idx" :class="['message-item', msg.role]">
            <div class="message-avatar">
              <UserOutlined v-if="msg.role === 'user'" />
              <RobotOutlined v-else />
            </div>
            <div class="message-content">
              <div class="message-text">{{ msg.content }}</div>
              <div class="message-meta" v-if="msg.toolCalls">
                <span class="tool-call-badge" v-for="(tc, i) in msg.toolCalls" :key="i">
                  <ApiOutlined /> {{ tc.name }}
                </span>
              </div>
            </div>
          </div>
          <div v-if="streaming" class="message-item assistant">
            <div class="message-avatar"><RobotOutlined /></div>
            <div class="message-content">
              <div class="typing-indicator">
                <span></span><span></span><span></span>
              </div>
            </div>
          </div>
        </div>

        <div class="input-area">
          <a-textarea
            v-model:value="inputText"
            :rows="2"
            placeholder="输入消息测试智能体..."
            @pressEnter.prevent="handleSend"
            class="chat-input"
          />
          <a-button type="primary" :loading="streaming" @click="handleSend" :disabled="!inputText.trim()">
            <template #icon><SendOutlined /></template>
            发送
          </a-button>
        </div>
      </div>

      <!-- 右侧：信息面板 -->
      <div class="info-panel">
        <div class="glass-card">
          <div class="card-label">
            <InfoCircleOutlined class="label-icon" />
            智能体信息
          </div>
          <div class="info-grid">
            <div class="info-item">
              <span class="info-label">类型</span>
              <span class="zs-tag tag-info">{{ agent?.type }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">模型</span>
              <span class="info-value">{{ agent?.modelName || '-' }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">温度</span>
              <span class="info-value mono">{{ agent?.temperature ?? 0.7 }}</span>
            </div>
            <div class="info-item">
              <span class="info-label">最大Token</span>
              <span class="info-value mono">{{ agent?.maxTokens ?? 4096 }}</span>
            </div>
          </div>
        </div>

        <div class="glass-card" v-if="parsedToolIds.length">
          <div class="card-label">
            <ToolOutlined class="label-icon" />
            绑定工具
          </div>
          <div class="tools-list">
            <div v-for="(toolId, idx) in parsedToolIds" :key="idx" class="tool-item">
              <ApiOutlined class="tool-icon" />
              <span class="tool-name">工具 #{{ toolId }}</span>
            </div>
          </div>
        </div>

        <div class="glass-card" v-if="debugLogs.length">
          <div class="card-label">
            <BugOutlined class="label-icon" />
            调试日志
          </div>
          <div class="logs-area">
            <div v-for="(log, idx) in debugLogs" :key="idx" :class="['log-item', `log-${log.level}`]">
              <span class="log-time">{{ log.time }}</span>
              <span class="log-msg">{{ log.message }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  ArrowLeftOutlined, MessageOutlined, UserOutlined, RobotOutlined,
  SendOutlined, ApiOutlined, InfoCircleOutlined, ToolOutlined, BugOutlined,
} from '@ant-design/icons-vue'
import { agentApi } from '@/api/agent'
import type { Agent } from '@/api/types'

const router = useRouter()
const route = useRoute()
const agentId = Number(route.params.id)
const agent = ref<Agent | null>(null)
const messagesRef = ref<HTMLElement>()
const inputText = ref('')
const streaming = ref(false)
const threadId = ref<string | undefined>()
const messages = ref<Array<{ role: string; content: string; toolCalls?: any[] }>>([])
const debugLogs = ref<Array<{ time: string; level: string; message: string }>>([])

const parsedToolIds = computed(() => {
  if (!agent.value?.toolIds) return []
  try {
    return JSON.parse(agent.value.toolIds) as number[]
  } catch {
    return []
  }
})

onMounted(async () => {
  agent.value = await agentApi.getById(agentId)
})

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesRef.value) {
      messagesRef.value.scrollTop = messagesRef.value.scrollHeight
    }
  })
}

const addLog = (level: string, message: string) => {
  const time = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  debugLogs.value.push({ time, level, message })
}

const handleSend = async () => {
    if (!inputText.value.trim() || streaming.value) return
    const userMsg = inputText.value.trim()
    messages.value.push({ role: 'user', content: userMsg })
    inputText.value = ''
    scrollToBottom()

    streaming.value = true
    addLog('info', `发送消息: ${userMsg.substring(0, 50)}...`)

    const assistantMsgIndex = messages.value.length
    messages.value.push({
      role: 'assistant',
      content: '',
      toolCalls: undefined,
    })

    try {
      for await (const { event, data } of agentApi.stream(agentId, userMsg, threadId.value)) {
        if (event === 'meta') {
          try {
            const meta = JSON.parse(data)
            threadId.value = meta.threadId
          } catch {}
        } else if (event === 'chunk') {
          messages.value[assistantMsgIndex].content += data
          scrollToBottom()
        } else if (event === 'done') {
          try {
            const done = JSON.parse(data)
            if (done.threadId) threadId.value = done.threadId
          } catch {}
        } else if (event === 'error') {
          messages.value[assistantMsgIndex].content += `\n[错误] ${data}`
          addLog('error', `流式错误: ${data}`)
        }
      }
      addLog('info', `收到响应`)
    } catch (e: any) {
      messages.value[assistantMsgIndex].content = `错误: ${e.message}`
      addLog('error', `请求失败: ${e.message}`)
    } finally {
      streaming.value = false
      scrollToBottom()
    }
  }
</script>

<style scoped>
/* 赛博朋克深色风格 */
.debug-page {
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

.debug-layout {
  display: grid;
  grid-template-columns: 1fr 340px;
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

.chat-panel {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 200px);
}

.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-4);
  background: rgba(6, 11, 24, 0.5);
  border-radius: var(--radius-md);
  border: 1px solid var(--card-border);
  margin-bottom: var(--space-4);
}

.empty-chat {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: var(--color-gray-500);
}

.empty-icon {
  font-size: 48px;
  margin-bottom: var(--space-4);
  color: var(--color-gray-400);
}

.message-item {
  display: flex;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-item.user .message-avatar {
  background: rgba(0, 240, 255, 0.15);
  color: var(--color-primary-500);
}

.message-item.assistant .message-avatar {
  background: rgba(139, 92, 246, 0.15);
  color: var(--color-accent-500);
}

.message-content {
  max-width: 70%;
}

.message-text {
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  font-size: var(--text-sm);
  line-height: 1.6;
}

.message-item.user .message-text {
  background: rgba(0, 240, 255, 0.1);
  border: 1px solid rgba(0, 240, 255, 0.2);
  color: var(--color-gray-800);
}

.message-item.assistant .message-text {
  background: rgba(139, 92, 246, 0.1);
  border: 1px solid rgba(139, 92, 246, 0.2);
  color: var(--color-gray-800);
}

.message-meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-2);
}

.tool-call-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: var(--radius-sm);
  background: rgba(0, 255, 136, 0.1);
  color: var(--color-success-500);
  border: 1px solid rgba(0, 255, 136, 0.2);
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: var(--space-3) var(--space-4);
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-accent-500);
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) { animation-delay: 0.2s; }
.typing-indicator span:nth-child(3) { animation-delay: 0.4s; }

@keyframes typing {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-8px); opacity: 1; }
}

.input-area {
  display: flex;
  gap: var(--space-3);
}

.chat-input {
  flex: 1;
  border-radius: var(--radius-md) !important;
  border-color: var(--color-gray-300) !important;
  background: rgba(17, 26, 51, 0.6) !important;
  color: var(--color-gray-800) !important;
}

.chat-input:focus {
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 0 3px rgba(0, 240, 255, 0.12), var(--glow-cyan) !important;
}

.info-panel {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-3);
}

.info-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.info-label {
  font-size: var(--text-xs);
  color: var(--color-gray-500);
}

.info-value {
  font-size: var(--text-sm);
  color: var(--color-gray-700);
  font-weight: var(--font-semibold);
}

.info-value.mono {
  font-family: var(--font-mono);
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

.tag-info {
  color: var(--color-primary-500);
  background: rgba(0, 240, 255, 0.1);
}

.tools-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.tool-item {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-2) var(--space-3);
  background: rgba(0, 255, 136, 0.05);
  border-radius: var(--radius-sm);
  border: 1px solid rgba(0, 255, 136, 0.1);
}

.tool-icon {
  color: var(--color-success-500);
  font-size: 12px;
}

.tool-name {
  font-size: var(--text-xs);
  color: var(--color-gray-700);
}

.logs-area {
  max-height: 200px;
  overflow-y: auto;
}

.log-item {
  display: flex;
  gap: var(--space-2);
  padding: var(--space-1) 0;
  font-size: 11px;
  border-bottom: 1px solid rgba(42, 58, 92, 0.3);
}

.log-time {
  color: var(--color-gray-500);
  font-family: var(--font-mono);
  flex-shrink: 0;
}

.log-msg {
  color: var(--color-gray-700);
}

.log-error .log-msg { color: var(--color-error-500); }
.log-warn .log-msg { color: var(--color-warning-500); }

/* 响应式 */
@media (max-width: 768px) {
  .debug-layout {
    grid-template-columns: 1fr;
  }

  .chat-panel {
    height: 50vh;
  }
}
</style>
