<template>
  <div>
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">技能管理</h2>
        <span class="page-count">监控和管理技能系统状态</span>
      </div>
      <div class="header-right">
        <a-button type="primary" @click="loadSystemStatus">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
        <a-button @click="reloadSkills">
          <template #icon><SyncOutlined /></template>
          重载技能
        </a-button>
      </div>
    </div>

    <a-spin :spinning="loading">
      <!-- 系统状态卡片 -->
      <div class="status-cards" v-if="systemStatus">
        <a-card class="status-card">
          <template #title>
            <div class="card-title">
              <AppstoreOutlined class="title-icon" />
              技能注册表
            </div>
          </template>
          <div v-if="systemStatus.skillRegistryEnabled" class="status-content">
            <a-descriptions :column="1" bordered size="small">
              <a-descriptions-item label="状态">
                <a-tag color="green">已启用</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="类型">{{ systemStatus.skillRegistryType }}</a-descriptions-item>
              <a-descriptions-item label="技能数量">{{ systemStatus.skillCount }}</a-descriptions-item>
            </a-descriptions>
            <div class="skill-tags" v-if="systemStatus.skillNames && systemStatus.skillNames.length">
              <a-tag v-for="skill in systemStatus.skillNames" :key="skill" class="skill-tag">
                {{ skill }}
              </a-tag>
            </div>
          </div>
          <div v-else>
            <a-empty description="技能注册表未启用" />
          </div>
        </a-card>

        <a-card class="status-card">
          <template #title>
            <div class="card-title">
              <ApiOutlined class="title-icon" />
              Skills Hook
            </div>
          </template>
          <div v-if="systemStatus.skillsHookEnabled" class="status-content">
            <a-descriptions :column="1" bordered size="small">
              <a-descriptions-item label="状态">
                <a-tag color="green">已启用</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="自动重载">
                <a-tag :color="systemStatus.autoReloadEnabled ? 'green' : 'orange'">
                  {{ systemStatus.autoReloadEnabled ? '已启用' : '未启用' }}
                </a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="Hook 技能数">{{ systemStatus.hookSkillCount }}</a-descriptions-item>
            </a-descriptions>
          </div>
          <div v-else>
            <a-empty description="Skills Hook 未启用" />
          </div>
        </a-card>

        <a-card class="status-card">
          <template #title>
            <div class="card-title">
              <ToolOutlined class="title-icon" />
              工具绑定
            </div>
          </template>
          <div v-if="systemStatus.toolBindingsEnabled" class="status-content">
            <a-descriptions :column="1" bordered size="small">
              <a-descriptions-item label="状态">
                <a-tag color="green">已启用</a-tag>
              </a-descriptions-item>
              <a-descriptions-item label="绑定工具的技能数">{{ systemStatus.skillsWithTools?.length || 0 }}</a-descriptions-item>
              <a-descriptions-item label="工具总数">{{ systemStatus.totalToolsBound }}</a-descriptions-item>
            </a-descriptions>
            <div class="tool-bindings" v-if="systemStatus.skillToolCounts">
              <div v-for="[skill, count] in Object.entries(systemStatus.skillToolCounts)" :key="skill" class="tool-binding-item">
                <span class="skill-name">{{ skill }}</span>
                <a-tag color="cyan">{{ count }} 工具</a-tag>
              </div>
            </div>
          </div>
          <div v-else>
            <a-empty description="工具绑定未启用" />
          </div>
        </a-card>
      </div>

      <!-- 技能详情列表 -->
      <a-card class="skills-detail-card" style="margin-top: 24px">
        <template #title>
          <div class="card-title">
            <InfoCircleOutlined class="title-icon" />
            技能详情
          </div>
        </template>
        <a-table :columns="skillColumns" :data-source="skillDetails" :loading="skillDetailsLoading">
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'tools'">
              <a-tag v-for="tool in record.boundTools" :key="tool.name" color="blue">
                {{ tool.name }}
              </a-tag>
            </template>
            <template v-else-if="column.key === 'status'">
              <a-tag :color="record.skillExists ? 'green' : 'orange'">
                {{ record.skillExists ? '已安装' : '未安装' }}
              </a-tag>
            </template>
          </template>
        </a-table>
      </a-card>
    </a-spin>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, h } from 'vue'
import { message } from 'ant-design-vue'
import {
  ReloadOutlined,
  SyncOutlined,
  AppstoreOutlined,
  ApiOutlined,
  ToolOutlined,
  InfoCircleOutlined,
  ExclamationCircleOutlined,
  CheckCircleOutlined
} from '@ant-design/icons-vue'
import axios from 'axios'

const loading = ref(false)
const skillDetailsLoading = ref(false)
const systemStatus = ref<any>(null)
const skillDetails = ref<any[]>([])

const skillColumns = [
  { title: '技能名称', dataIndex: 'skillName', key: 'skillName', width: 180 },
  { title: '状态', dataIndex: 'status', key: 'status', width: 100 },
  { title: '绑定工具数', dataIndex: 'toolCount', key: 'toolCount', width: 120 },
  { title: '绑定工具', dataIndex: 'tools', key: 'tools' }
]

const loadSystemStatus = async () => {
  loading.value = true
  try {
    const response = await axios.get('/api/skill-management/status')
    if (response.data.code === 200) {
      systemStatus.value = response.data.data
      message.success('系统状态加载成功')
      
      // 自动加载技能详情
      await loadSkillDetails()
    } else {
      message.error(response.data.message || '加载失败')
    }
  } catch (e: any) {
    message.error(e.message || '加载系统状态失败')
  } finally {
    loading.value = false
  }
}

const loadSkillDetails = async () => {
  if (!systemStatus.value?.skillNames) return
  
  skillDetailsLoading.value = true
  try {
    const details = []
    for (const skillName of systemStatus.value.skillNames) {
      try {
        const response = await axios.get(`/api/skill-management/skills/${skillName}/detail`)
        if (response.data.code === 200) {
          details.push(response.data.data)
        }
      } catch (e) {
        console.error(`加载技能 ${skillName} 详情失败`, e)
      }
    }
    skillDetails.value = details
  } finally {
    skillDetailsLoading.value = false
  }
}

const reloadSkills = async () => {
  try {
    const response = await axios.post('/api/skill-management/reload')
    if (response.data.code === 200) {
      message.success('技能重载成功')
      await loadSystemStatus()
    } else {
      message.error(response.data.message || '重载失败')
    }
  } catch (e: any) {
    message.error(e.message || '重载技能失败')
  }
}

onMounted(() => {
  loadSystemStatus()
})
</script>

<style scoped>
.status-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

.status-card {
  min-height: 280px;
}

.card-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
}

.title-icon {
  font-size: 18px;
  color: #1890ff;
}

.status-content {
  margin-top: 8px;
}

.skill-tags {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.skill-tag {
  background: rgba(24, 144, 255, 0.1);
  border: 1px solid rgba(24, 144, 255, 0.3);
  color: #1890ff;
}

.tool-bindings {
  margin-top: 12px;
}

.tool-binding-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px dashed #f0f0f0;
}

.tool-binding-item:last-child {
  border-bottom: none;
}

.skill-name {
  font-weight: 500;
  color: #333;
}

.skills-detail-card {
  margin-top: 24px;
}
</style>
