<template>
  <div class="agent-form-page">
    <a-page-header :title="isEdit ? '编辑智能体' : '创建智能体'" @back="router.back()" />

    <a-form :model="form" :label-col="{ span: 4 }" :wrapper-col="{ span: 16 }" @finish="handleSubmit">
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="basic" tab="基础配置">
          <a-form-item label="名称" name="name" :rules="[{ required: true, message: '请输入名称' }]">
            <a-input v-model:value="form.name" placeholder="智能体名称" />
          </a-form-item>
          <a-form-item label="描述">
            <a-textarea v-model:value="form.description" :rows="3" placeholder="描述" />
          </a-form-item>
          <a-form-item label="类型">
            <a-select v-model:value="form.type" placeholder="选择类型">
              <a-select-option value="REACT">ReAct</a-select-option>
              <a-select-option value="FUNCTION_CALL">Function Call</a-select-option>
              <a-select-option value="TOOL_AGENT">Tool Agent</a-select-option>
              <a-select-option value="PLANNER">Planner</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="模型配置">
            <a-select v-model:value="form.mcpConfigId" placeholder="选择模型配置" :options="modelOptions" :field-names="{ label: 'name', value: 'id' }" />
          </a-form-item>
          <a-form-item label="系统提示词">
            <a-textarea v-model:value="form.systemPrompt" :rows="6" placeholder="系统提示词" />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="tools" tab="工具绑定">
          <a-form-item label="选择工具">
            <a-select
              v-model:value="selectedTools"
              mode="multiple"
              placeholder="选择要绑定的工具"
              :options="toolOptions"
              :field-names="{ label: 'name', value: 'id' }"
              style="width: 100%"
            />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="skills" tab="技能绑定">
          <a-form-item label="选择技能">
            <a-select
              v-model:value="selectedSkills"
              mode="multiple"
              placeholder="选择要绑定的技能"
              :options="skillOptions"
              style="width: 100%"
            />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="advanced" tab="高级配置">
          <a-form-item label="温度">
            <a-slider v-model:value="form.temperature" :min="0" :max="2" :step="0.1" />
          </a-form-item>
          <a-form-item label="最大Token">
            <a-input-number v-model:value="form.maxTokens" :min="1" :max="128000" style="width: 100%" />
          </a-form-item>
          <a-form-item label="最大迭代次数">
            <a-input-number v-model:value="form.maxIterations" :min="1" :max="100" style="width: 100%" />
          </a-form-item>
          <a-form-item label="记忆类型">
            <a-select v-model:value="form.memoryType" placeholder="选择记忆类型">
              <a-select-option value="NONE">无记忆</a-select-option>
              <a-select-option value="CONVERSATION">对话记忆</a-select-option>
              <a-select-option value="SUMMARY">摘要记忆</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="钩子配置">
            <a-textarea v-model:value="form.hooksConfig" :rows="3" placeholder="JSON格式钩子配置" />
          </a-form-item>
        </a-tab-pane>
      </a-tabs>

      <a-form-item :wrapper-col="{ offset: 4, span: 16 }">
        <a-space>
          <a-button type="primary" html-type="submit" :loading="submitting">保存</a-button>
          <a-button @click="router.back()">取消</a-button>
        </a-space>
      </a-form-item>
    </a-form>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { agentApi } from '@/api/agent'
import { mcpApi } from '@/api/mcp'
import { toolApi } from '@/api/tool'
import { skillApi } from '@/api/skill'
import type { AgentForm as AgentFormType } from '@/api/types'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const activeTab = ref('basic')
const submitting = ref(false)
const modelOptions = ref<any[]>([])
const toolOptions = ref<any[]>([])
const skillOptions = ref<any[]>([])
const selectedTools = ref<number[]>([])
const selectedSkills = ref<string[]>([])

const form = reactive<AgentFormType>({
  name: '', description: '', type: 'REACT', mcpConfigId: undefined,
  systemPrompt: '', temperature: 0.7, maxTokens: 4096,
  maxIterations: 10, memoryType: 'NONE', hooksConfig: '',
})

onMounted(async () => {
  const [models, tools, skillStatus] = await Promise.all([
    mcpApi.list({ page: 0, size: 100 }),
    toolApi.list({ page: 0, size: 100 }),
    skillApi.getSkillSystemStatus().catch(() => null),
  ])
  modelOptions.value = models.records || []
  toolOptions.value = tools.records || []
  if (skillStatus?.skillNames) {
    skillOptions.value = skillStatus.skillNames.map(name => ({ label: name, value: name }))
  }

  if (isEdit.value) {
    const agent = await agentApi.getById(Number(route.params.id))
    Object.assign(form, {
      name: agent.name, description: agent.description, type: agent.type,
      mcpConfigId: agent.mcpConfigId, systemPrompt: agent.systemPrompt,
      temperature: agent.temperature ?? 0.7, maxTokens: agent.maxTokens ?? 4096,
      maxIterations: agent.maxIterations ?? 10, memoryType: agent.memoryType || 'NONE',
      hooksConfig: agent.hooksConfig,
    })
    if (agent.toolIds) {
      try {
        selectedTools.value = JSON.parse(agent.toolIds)
      } catch {
        selectedTools.value = []
      }
    }
    if (agent.skillIds) {
      try {
        selectedSkills.value = JSON.parse(agent.skillIds)
      } catch {
        selectedSkills.value = []
      }
    }
  }
})

const handleSubmit = async () => {
  submitting.value = true
  try {
    const data = { ...form, toolIds: selectedTools.value, skillIds: selectedSkills.value }
    if (isEdit.value) {
      await agentApi.update(Number(route.params.id), data)
      message.success('更新成功')
    } else {
      await agentApi.create(data)
      message.success('创建成功')
    }
    router.push('/agents')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.agent-form-page {
  animation: fadeInUp 0.4s var(--ease-default);
}

::deep(.ant-page-header) {
  padding: 0 0 var(--space-5);
  margin-bottom: var(--space-5);
  border-bottom: 1px solid rgba(0, 240, 255, 0.1);
}

::deep(.ant-page-header .ant-page-header-heading-title) {
  font-size: var(--text-2xl) !important;
  font-weight: var(--font-bold) !important;
}

::deep(.ant-page-header .ant-page-header-back:hover) {
  text-shadow: 0 0 10px rgba(0, 240, 255, 0.5);
}

::deep(.ant-tabs .ant-tabs-ink-bar) {
  background: linear-gradient(90deg, var(--color-primary-500), var(--color-accent-500)) !important;
  height: 3px;
  border-radius: 2px;
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.5);
}

::deep(.ant-tabs .ant-tabs-tab-active .ant-tabs-tab-btn) {
  text-shadow: 0 0 10px rgba(0, 240, 255, 0.3);
}

::deep(.ant-tabs .ant-tabs-content-holder) {
  padding: var(--space-4) 0;
}

::deep(.ant-slider .ant-slider-track) {
  background: var(--color-primary-500) !important;
}

::deep(.ant-slider .ant-slider-handle) {
  border-color: var(--color-primary-500) !important;
  box-shadow: 0 0 8px rgba(0, 240, 255, 0.4) !important;
}
</style>
