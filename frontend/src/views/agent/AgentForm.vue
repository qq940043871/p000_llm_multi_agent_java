<template>
  <div>
    <a-page-header :title="isEdit ? '编辑智能体' : '创建智能体'" @back="router.back()" />

    <a-form
      :model="form"
      :label-col="{ span: 4 }"
      :wrapper-col="{ span: 16 }"
      @finish="handleSubmit"
    >
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="basic" tab="基础信息">
          <a-form-item label="名称" name="name" :rules="[{ required: true, message: '请输入名称' }]">
            <a-input v-model:value="form.name" placeholder="智能体名称" />
          </a-form-item>
          <a-form-item label="描述">
            <a-textarea v-model:value="form.description" :rows="3" placeholder="智能体描述" />
          </a-form-item>
          <a-form-item label="角色人设">
            <a-textarea v-model:value="form.persona" :rows="3" placeholder="智能体角色人设描述" />
          </a-form-item>
          <a-form-item label="类型">
            <a-select v-model:value="form.type">
              <a-select-option value="REACT">ReactAgent</a-select-option>
              <a-select-option value="FUNCTION_CALLING">Function Calling</a-select-option>
              <a-select-option value="SIMPLE">Simple</a-select-option>
            </a-select>
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="model" tab="模型配置">
          <a-form-item label="模型方案">
            <a-select v-model:value="form.provider" placeholder="选择模型方案">
              <a-select-option value="VOLCENGINE_CODING_PLAN">火山引擎 CodingPlan</a-select-option>
              <a-select-option value="XIAOMI_CODING_PLAN">小米 CodingPlan</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="模型名称">
            <a-input v-model:value="form.modelName" placeholder="如 doubao-pro-32k" />
          </a-form-item>
          <a-form-item label="温度">
            <a-slider v-model:value="form.temperature" :min="0" :max="2" :step="0.1" />
          </a-form-item>
          <a-form-item label="最大Token">
            <a-input-number v-model:value="form.maxTokens" :min="256" :max="32768" style="width: 100%" />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="prompt" tab="系统提示词">
          <a-form-item label="提示词">
            <a-textarea v-model:value="form.systemPrompt" :rows="10" placeholder="系统提示词，支持变量 {{variable}}" />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="tools" tab="工具绑定">
          <a-form-item label="绑定工具">
            <a-select
              v-model:value="selectedToolIds"
              mode="multiple"
              placeholder="选择要绑定的工具"
              :options="toolOptions"
              :field-names="{ label: 'name', value: 'id' }"
              style="width: 100%"
            />
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="advanced" tab="高级配置">
          <a-form-item label="记忆类型">
            <a-select v-model:value="form.memoryType" placeholder="选择记忆类型">
              <a-select-option value="MEMORY_SAVER">MemorySaver（内存）</a-select-option>
              <a-select-option value="DATABASE">数据库持久化</a-select-option>
            </a-select>
          </a-form-item>
          <a-form-item label="最大迭代">
            <a-input-number v-model:value="form.maxIterations" :min="1" :max="100" style="width: 100%" />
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
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { agentApi } from '@/api/agent'
import { toolApi } from '@/api/tool'
import type { AgentForm as AgentFormType } from '@/api/types'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const activeTab = ref('basic')
const submitting = ref(false)
const selectedToolIds = ref<number[]>([])
const toolOptions = ref<any[]>([])

const form = reactive<AgentFormType>({
  name: '',
  description: '',
  persona: '',
  type: 'REACT',
  provider: 'VOLCENGINE_CODING_PLAN',
  modelName: 'doubao-pro-32k',
  temperature: 0.7,
  maxTokens: 4096,
  systemPrompt: '',
  memoryType: 'MEMORY_SAVER',
  maxIterations: 10,
})

onMounted(async () => {
  const toolRes = await toolApi.list({ page: 0, size: 100 })
  toolOptions.value = toolRes.records || []

  if (isEdit.value) {
    const id = Number(route.params.id)
    const agent = await agentApi.getById(id)
    Object.assign(form, {
      name: agent.name,
      description: agent.description,
      persona: agent.persona,
      type: agent.type,
      provider: agent.provider,
      modelName: agent.modelName,
      temperature: agent.temperature,
      maxTokens: agent.maxTokens,
      systemPrompt: agent.systemPrompt,
      memoryType: agent.memoryType,
      maxIterations: agent.maxIterations,
    })
    if (agent.toolIds) {
      try { selectedToolIds.value = JSON.parse(agent.toolIds) } catch {}
    }
  }
})

const handleSubmit = async () => {
  submitting.value = true
  try {
    const data = { ...form, toolIds: selectedToolIds.value }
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
:deep(.ant-page-header) {
  padding: 0 0 24px;
  margin-bottom: 24px;
  border-bottom: 2px solid var(--border-color);
}

:deep(.ant-page-header .ant-page-header-heading-title) {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-primary);
}

:deep(.ant-page-header .ant-page-header-back) {
  color: var(--primary-color);
}

:deep(.ant-tabs .ant-tabs-nav) {
  margin-bottom: 24px;
}

:deep(.ant-tabs .ant-tabs-tab) {
  font-weight: 600;
  padding: 12px 20px;
  transition: all var(--transition-normal);
}

:deep(.ant-tabs .ant-tabs-tab-active .ant-tabs-tab-btn) {
  color: var(--primary-color);
}

:deep(.ant-tabs .ant-tabs-ink-bar) {
  background: var(--primary-color);
  height: 3px;
  border-radius: 2px;
}

:deep(.ant-form-item-label > label) {
  font-weight: 600;
  color: var(--text-primary);
}

:deep(.ant-slider .ant-slider-rail) {
  background: var(--border-color);
}

:deep(.ant-slider .ant-slider-track) {
  background: var(--primary-color);
}

:deep(.ant-slider .ant-slider-handle::after) {
  border-color: var(--primary-color);
  box-shadow: 0 0 0 3px rgba(255, 159, 67, 0.2);
}

:deep(.ant-slider:hover .ant-slider-track) {
  background: var(--primary-hover);
}

:deep(.ant-tabs .ant-tabs-content-holder) {
  padding: 16px 0;
}
</style>
