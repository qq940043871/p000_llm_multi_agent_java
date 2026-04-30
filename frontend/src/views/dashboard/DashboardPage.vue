<template>
  <div class="dashboard-page">
    <!-- 欢迎区 -->
    <div class="welcome-section fade-in-up">
      <div class="welcome-bg-effects">
        <div class="welcome-orb orb-1"></div>
        <div class="welcome-orb orb-2"></div>
        <div class="welcome-grid-lines"></div>
      </div>
      <div class="welcome-text">
        <h1 class="welcome-title">
          <span class="title-greeting">欢迎回来</span>
          <span class="title-emoji">👋</span>
        </h1>
        <p class="welcome-desc">智枢为你统筹所有智能体，让效率触手可及</p>
        <div class="welcome-stats">
          <div class="mini-stat">
            <span class="mini-stat-value">{{ agentCount }}</span>
            <span class="mini-stat-label">智能体</span>
          </div>
          <div class="mini-stat-divider"></div>
          <div class="mini-stat">
            <span class="mini-stat-value">{{ toolCount }}</span>
            <span class="mini-stat-label">工具</span>
          </div>
          <div class="mini-stat-divider"></div>
          <div class="mini-stat">
            <span class="mini-stat-value">{{ mcpCount }}</span>
            <span class="mini-stat-label">模型</span>
          </div>
        </div>
      </div>
      <div class="welcome-actions">
        <a-button type="primary" size="large" @click="router.push('/agents/create')">
          <template #icon><PlusOutlined /></template>
          创建智能体
        </a-button>
        <a-button size="large" @click="router.push('/workspaces/create')">
          <template #icon><ClusterOutlined /></template>
          新建工作空间
        </a-button>
      </div>
    </div>

    <!-- 统计卡片 -->
    <div class="stats-grid fade-in-up" style="animation-delay: 0.05s">
      <div class="stat-card" v-for="stat in statsCards" :key="stat.key" @click="router.push(stat.link)">
        <div class="stat-card-glow" :style="{ background: stat.glowColor }"></div>
        <div class="stat-icon" :style="{ background: stat.iconBg }">
          <component :is="stat.icon" :style="{ color: stat.iconColor }" />
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ stat.value }}</div>
          <div class="stat-label">{{ stat.label }}</div>
        </div>
        <div v-if="stat.change" class="stat-change" :class="stat.changeType">
          <ArrowUpOutlined v-if="stat.changeType === 'up'" />
          <ArrowDownOutlined v-else />
          {{ stat.change }}
        </div>
      </div>
    </div>

    <!-- 双列布局 -->
    <div class="dashboard-grid">
      <!-- 最近活动 -->
      <div class="section-card fade-in-up" style="animation-delay: 0.1s">
        <div class="section-header">
          <h3 class="section-title">
            <span class="section-icon">⚡</span>
            最近活动
          </h3>
          <a-button type="link" size="small">查看全部</a-button>
        </div>
        <div class="activity-list" v-if="recentActivities.length">
          <div class="activity-item" v-for="(act, idx) in recentActivities" :key="idx">
            <div class="activity-icon" :style="{ background: act.bg }">
              <component :is="act.icon" :style="{ color: act.color }" />
            </div>
            <div class="activity-content">
              <div class="activity-text">
                <span class="activity-name">{{ act.name }}</span>
                {{ act.action }}
              </div>
              <div class="activity-time">{{ act.time }}</div>
            </div>
            <a-tag :color="act.tagColor" size="small">{{ act.tag }}</a-tag>
          </div>
        </div>
        <a-empty v-else description="暂无活动" :image-style="{ height: '48px' }" />
      </div>

      <!-- 活跃智能体 -->
      <div class="section-card fade-in-up" style="animation-delay: 0.15s">
        <div class="section-header">
          <h3 class="section-title">
            <span class="section-icon">🤖</span>
            活跃智能体
          </h3>
          <a-button type="link" size="small" @click="router.push('/agents')">管理</a-button>
        </div>
        <div class="active-agents" v-if="activeAgents.length">
          <div class="active-agent-item" v-for="agent in activeAgents" :key="agent.id" @click="router.push(`/agents/${agent.id}/debug`)">
            <div class="agent-mini-avatar" :style="{ background: getAgentGradient(agent.id) }">
              <RobotOutlined style="color: white; font-size: 14px" />
            </div>
            <div class="agent-mini-info">
              <div class="agent-mini-name">{{ agent.name }}</div>
              <div class="agent-mini-desc text-truncate">{{ agent.description || '暂无描述' }}</div>
            </div>
            <div class="agent-mini-status">
              <span class="status-dot active"></span>
            </div>
          </div>
        </div>
        <a-empty v-else description="暂无活跃智能体" :image-style="{ height: '48px' }" />
      </div>
    </div>

    <!-- 快速入口 -->
    <div class="section-card fade-in-up" style="animation-delay: 0.2s">
      <div class="section-header">
        <h3 class="section-title">
          <span class="section-icon">🚀</span>
          快速入口
        </h3>
      </div>
      <div class="quick-grid">
        <div class="quick-item" v-for="item in quickEntries" :key="item.label" @click="router.push(item.path)">
          <div class="quick-icon" :style="{ background: item.bg, color: item.color }">
            <component :is="item.icon" />
          </div>
          <div class="quick-label">{{ item.label }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useRequest } from 'vue-request'
import {
  PlusOutlined,
  ClusterOutlined,
  RobotOutlined,
  ToolOutlined,
  ApiOutlined,
  ArrowUpOutlined,
  ArrowDownOutlined,
  ThunderboltOutlined,
  CodeOutlined,
  PictureOutlined,
  VideoCameraOutlined,
  BugOutlined,
} from '@ant-design/icons-vue'
import { agentApi } from '@/api/agent'
import { toolApi } from '@/api/tool'
import { workspaceApi } from '@/api/workspace'
import { mcpApi } from '@/api/mcp'
import type { Agent } from '@/api/types'

const router = useRouter()

const { data: agentData } = useRequest(() => agentApi.list({ page: 0, size: 100 }), { manual: false })
const { data: toolData } = useRequest(() => toolApi.list({ page: 0, size: 100 }), { manual: false })
const { data: workspaceData } = useRequest(() => workspaceApi.list({ page: 0, size: 100 }), { manual: false })
const { data: mcpData } = useRequest(() => mcpApi.list({ page: 0, size: 100 }), { manual: false })

const agentCount = computed(() => agentData.value?.total || 0)
const toolCount = computed(() => toolData.value?.total || 0)
const workspaceCount = computed(() => workspaceData.value?.total || 0)
const mcpCount = computed(() => mcpData.value?.total || 0)

const activeAgents = computed(() =>
  (agentData.value?.records || []).filter((a: Agent) => a.status === 'ENABLED').slice(0, 5)
)

const statsCards = computed(() => [
  {
    key: 'agents',
    label: '智能体',
    value: agentCount.value,
    icon: RobotOutlined,
    iconBg: 'rgba(0, 240, 255, 0.1)',
    iconColor: '#00F0FF',
    glowColor: 'rgba(0, 240, 255, 0.05)',
    change: '+2',
    changeType: 'up',
    link: '/agents',
  },
  {
    key: 'tools',
    label: '工具',
    value: toolCount.value,
    icon: ToolOutlined,
    iconBg: 'rgba(217, 70, 239, 0.1)',
    iconColor: '#D946EF',
    glowColor: 'rgba(217, 70, 239, 0.05)',
    change: '+1',
    changeType: 'up',
    link: '/tools',
  },
  {
    key: 'mcp',
    label: '模型配置',
    value: mcpCount.value,
    icon: ApiOutlined,
    iconBg: 'rgba(255, 107, 43, 0.1)',
    iconColor: '#FF6B2B',
    glowColor: 'rgba(255, 107, 43, 0.05)',
    link: '/mcp',
  },
  {
    key: 'workspaces',
    label: '工作空间',
    value: workspaceCount.value,
    icon: ClusterOutlined,
    iconBg: 'rgba(0, 255, 136, 0.1)',
    iconColor: '#00FF88',
    glowColor: 'rgba(0, 255, 136, 0.05)',
    change: '+1',
    changeType: 'up',
    link: '/workspaces',
  },
])

const recentActivities = computed(() => {
  const activities: any[] = []
  const agents = agentData.value?.records || []
  if (agents.length > 0) {
    activities.push({
      icon: RobotOutlined,
      bg: 'rgba(0, 240, 255, 0.1)',
      color: '#00F0FF',
      name: agents[0].name,
      action: '完成了调试',
      time: '刚刚',
      tag: '完成',
      tagColor: 'cyan',
    })
  }
  if (agents.length > 1) {
    activities.push({
      icon: ThunderboltOutlined,
      bg: 'rgba(217, 70, 239, 0.1)',
      color: '#D946EF',
      name: agents[1].name,
      action: '已上线运行',
      time: '15分钟前',
      tag: '运行中',
      tagColor: 'purple',
    })
  }
  activities.push(
    {
      icon: ToolOutlined,
      bg: 'rgba(0, 255, 136, 0.1)',
      color: '#00FF88',
      name: '图片生成工具',
      action: '测试通过',
      time: '1小时前',
      tag: '成功',
      tagColor: 'green',
    },
    {
      icon: ApiOutlined,
      bg: 'rgba(255, 107, 43, 0.1)',
      color: '#FF6B2B',
      name: '模型配置',
      action: '已更新参数',
      time: '3小时前',
      tag: '更新',
      tagColor: 'orange',
    },
  )
  return activities
})

const quickEntries = [
  { label: '创建智能体', icon: RobotOutlined, path: '/agents/create', bg: 'rgba(0, 240, 255, 0.1)', color: '#00F0FF' },
  { label: '调试智能体', icon: BugOutlined, path: '/agents', bg: 'rgba(217, 70, 239, 0.1)', color: '#D946EF' },
  { label: '创建工具', icon: ToolOutlined, path: '/tools/create', bg: 'rgba(0, 255, 136, 0.1)', color: '#00FF88' },
  { label: '模型配置', icon: ApiOutlined, path: '/mcp', bg: 'rgba(255, 107, 43, 0.1)', color: '#FF6B2B' },
  { label: '创建工作空间', icon: ClusterOutlined, path: '/workspaces/create', bg: 'rgba(255, 184, 0, 0.1)', color: '#FFB800' },
  { label: '代码工具', icon: CodeOutlined, path: '/tools', bg: 'rgba(0, 240, 255, 0.1)', color: '#00F0FF' },
  { label: '图片生成', icon: PictureOutlined, path: '/tools', bg: 'rgba(217, 70, 239, 0.1)', color: '#D946EF' },
  { label: '视频生成', icon: VideoCameraOutlined, path: '/tools', bg: 'rgba(255, 107, 43, 0.1)', color: '#FF6B2B' },
]

const gradients = [
  'linear-gradient(135deg, #00F0FF 0%, #0088AA 100%)',
  'linear-gradient(135deg, #D946EF 0%, #7B3FC0 100%)',
  'linear-gradient(135deg, #00FF88 0%, #00AA55 100%)',
  'linear-gradient(135deg, #FF6B2B 0%, #CC4400 100%)',
  'linear-gradient(135deg, #FFB800 0%, #CC8800 100%)',
]

const getAgentGradient = (id: number) => gradients[(id || 0) % gradients.length]
</script>

<style scoped>
.dashboard-page {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
  isolation: isolate;
}

.dashboard-page::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  pointer-events: none;
  background:
    radial-gradient(circle at 15% -10%, rgba(0, 240, 255, 0.14), transparent 40%),
    radial-gradient(circle at 90% 10%, rgba(217, 70, 239, 0.1), transparent 36%),
    radial-gradient(circle at 60% 120%, rgba(0, 255, 136, 0.08), transparent 34%);
}

/* ============================================================
   欢迎区 — 霓虹玻璃
   ============================================================ */
.welcome-section {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-10) var(--space-12);
  background: linear-gradient(120deg, rgba(17, 26, 51, 0.88), rgba(22, 32, 64, 0.7));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-xl);
  overflow: hidden;
  box-shadow: var(--shadow-md);
}

.welcome-bg-effects {
  position: absolute;
  inset: 0;
  pointer-events: none;
}

.welcome-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(60px);
  opacity: 0.4;
}

.orb-1 {
  width: 200px;
  height: 200px;
  background: var(--color-primary-500);
  top: -60px;
  right: -40px;
}

.orb-2 {
  width: 150px;
  height: 150px;
  background: var(--color-accent-500);
  bottom: -40px;
  left: 20%;
}

.welcome-grid-lines {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(0, 240, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 240, 255, 0.03) 1px, transparent 1px);
  background-size: 24px 24px;
}

.welcome-text {
  position: relative;
  z-index: 1;
}

.welcome-title {
  font-size: var(--text-3xl);
  font-weight: var(--font-bold);
  margin: 0 0 var(--space-2);
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.title-greeting {
  background: linear-gradient(135deg, var(--color-gray-900) 0%, var(--color-gray-700) 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
}

.title-emoji {
  font-size: 28px;
}

.welcome-desc {
  font-size: var(--text-base);
  color: var(--color-gray-500);
  margin: 0 0 var(--space-5);
}

.welcome-stats {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.mini-stat {
  display: flex;
  align-items: baseline;
  gap: var(--space-2);
}

.mini-stat-value {
  font-size: var(--text-xl);
  font-weight: var(--font-bold);
  color: var(--color-primary-500);
  text-shadow: 0 0 10px rgba(0, 240, 255, 0.3);
}

.mini-stat-label {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
}

.mini-stat-divider {
  width: 1px;
  height: 20px;
  background: var(--color-gray-300);
}

.welcome-actions {
  display: flex;
  gap: var(--space-3);
  position: relative;
  z-index: 1;
}

/* ============================================================
   统计卡片 — 霓虹玻璃
   ============================================================ */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-5);
}

.stat-card {
  position: relative;
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5) var(--space-6);
  min-height: 108px;
  display: flex;
  align-items: center;
  gap: var(--space-4);
  cursor: pointer;
  transition: all var(--duration-normal) var(--ease-default);
  overflow: hidden;
}

.stat-card-glow {
  position: absolute;
  inset: 0;
  opacity: 0;
  transition: opacity var(--duration-normal);
}

.stat-card:hover .stat-card-glow {
  opacity: 1;
}

.stat-card:hover {
  border-color: var(--card-hover-border);
  transform: translateY(-2px);
  box-shadow: var(--shadow-md), var(--glow-cyan);
}

.stat-icon {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  flex-shrink: 0;
  position: relative;
  z-index: 1;
}

.stat-info {
  flex: 1;
  min-width: 0;
  position: relative;
  z-index: 1;
}

.stat-value {
  font-size: var(--text-3xl);
  font-weight: var(--font-bold);
  color: var(--color-gray-900);
  line-height: 1.1;
}

.stat-label {
  font-size: var(--text-sm);
  color: var(--color-gray-500);
  margin-top: 4px;
  letter-spacing: 0.4px;
}

.stat-change {
  font-size: var(--text-xs);
  font-weight: var(--font-semibold);
  padding: 2px 6px;
  border-radius: var(--radius-sm);
  display: flex;
  align-items: center;
  gap: 2px;
  position: relative;
  z-index: 1;
}

.stat-change.up {
  color: var(--color-success-500);
  background: rgba(0, 255, 136, 0.1);
}

.stat-change.down {
  color: var(--color-error-500);
  background: rgba(255, 51, 102, 0.1);
}

/* ============================================================
   双列布局
   ============================================================ */
.dashboard-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-5);
}

/* 区域卡片 — 毛玻璃面板 */
.section-card {
  background: var(--card-bg);
  backdrop-filter: blur(var(--glass-blur));
  border: 1px solid var(--card-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: border-color var(--duration-fast), box-shadow var(--duration-fast), transform var(--duration-fast);
}

.section-card:hover {
  border-color: var(--card-hover-border);
  box-shadow: var(--shadow-sm);
  transform: translateY(-1px);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-4);
}

.section-title {
  font-size: var(--text-lg);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
  margin: 0;
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.section-icon {
  font-size: 18px;
}

/* ============================================================
   活动列表
   ============================================================ */
.activity-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.activity-item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  transition: all var(--duration-fast);
  cursor: pointer;
  border: 1px solid transparent;
}

.activity-item:hover {
  background: rgba(0, 240, 255, 0.05);
  border-color: rgba(0, 240, 255, 0.16);
}

.activity-icon {
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  flex-shrink: 0;
}

.activity-content {
  flex: 1;
  min-width: 0;
}

.activity-text {
  font-size: var(--text-sm);
  color: var(--color-gray-600);
  line-height: 1.4;
}

.activity-name {
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.activity-time {
  font-size: var(--text-xs);
  color: var(--color-gray-400);
  margin-top: 2px;
}

/* ============================================================
   活跃智能体列表
   ============================================================ */
.active-agents {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.active-agent-item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--duration-fast);
  border: 1px solid transparent;
}

.active-agent-item:hover {
  background: rgba(0, 240, 255, 0.05);
  border-color: rgba(0, 240, 255, 0.16);
}

.agent-mini-avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.agent-mini-info {
  flex: 1;
  min-width: 0;
}

.agent-mini-name {
  font-size: var(--text-sm);
  font-weight: var(--font-semibold);
  color: var(--color-gray-800);
}

.agent-mini-desc {
  font-size: var(--text-xs);
  color: var(--color-gray-400);
  margin-top: 1px;
}

.agent-mini-status {
  flex-shrink: 0;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: var(--radius-full);
  display: inline-block;
}

.status-dot.active {
  background: var(--color-success-500);
  box-shadow: 0 0 8px rgba(0, 255, 136, 0.5);
  animation: pulse 2s ease-in-out infinite;
}

/* ============================================================
   快速入口
   ============================================================ */
.quick-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-6) var(--space-3);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--duration-fast) var(--ease-default);
  border: 1px solid var(--card-border);
  background: rgba(17, 26, 51, 0.38);
}

.quick-item:hover {
  background: rgba(0, 240, 255, 0.08);
  border-color: var(--card-hover-border);
  transform: translateY(-2px);
  box-shadow: var(--shadow-sm);
}

.quick-icon {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  transition: all var(--duration-fast);
}

.quick-item:hover .quick-icon {
  box-shadow: 0 0 12px currentColor;
}

.quick-label {
  font-size: var(--text-sm);
  font-weight: var(--font-medium);
  color: var(--color-gray-600);
}

/* ============================================================
   响应式
   ============================================================ */
@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .quick-grid {
    grid-template-columns: repeat(4, 1fr);
  }
}

@media (max-width: 768px) {
  .welcome-section {
    flex-direction: column;
    text-align: center;
    padding: var(--space-6);
  }

  .welcome-stats {
    justify-content: center;
  }

  .welcome-actions {
    margin-top: var(--space-4);
    justify-content: center;
  }

  .stats-grid {
    grid-template-columns: 1fr 1fr;
    gap: var(--space-3);
  }

  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
