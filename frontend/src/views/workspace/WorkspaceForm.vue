<template>
  <div>
    <a-page-header :title="isEdit ? '编辑工作空间' : '创建工作空间'" @back="router.back()" />

    <a-form :model="form" :label-col="{ span: 4 }" :wrapper-col="{ span: 16 }" @finish="handleSubmit">
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="basic" tab="基础配置">
          <a-form-item label="名称" name="name" :rules="[{ required: true, message: '请输入名称' }]">
            <a-input v-model:value="form.name" placeholder="工作空间名称" />
          </a-form-item>
          <a-form-item label="描述">
            <a-textarea v-model:value="form.description" :rows="3" placeholder="描述" />
          </a-form-item>
          <a-form-item label="协同模式">
            <a-radio-group v-model:value="form.mode">
              <a-radio-button value="ROUTING">路由调度</a-radio-button>
              <a-radio-button value="SEQUENTIAL">串行协作</a-radio-button>
              <a-radio-button value="PARALLEL">并行协作</a-radio-button>
              <a-radio-button value="SUPERVISOR">主管模式</a-radio-button>
            </a-radio-group>
          </a-form-item>
        </a-tab-pane>

        <a-tab-pane key="agents" tab="关联智能体">
          <a-form-item label="选择智能体">
            <a-select
              v-model:value="selectedAgents"
              mode="multiple"
              placeholder="选择要关联的智能体"
              :options="agentOptions"
              :field-names="{ label: 'name', value: 'id' }"
              style="width: 100%"
              @change="handleAgentChange"
            />
          </a-form-item>

          <a-table v-if="agentBindings.length" :columns="bindingColumns" :data-source="agentBindings" :pagination="false" row-key="agentId" size="small">
            <template #bodyCell="{ column, record, index }">
              <template v-if="column.key === 'role'">
                <a-input v-model:value="record.role" size="small" placeholder="角色" />
              </template>
              <template v-if="column.key === 'action'">
                <a-button type="link" size="small" danger @click="removeAgent(index)">移除</a-button>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="rules" tab="调度规则">
          <a-form-item label="调度规则">
            <a-textarea v-model:value="form.dispatchRules" :rows="5" placeholder="JSON格式调度规则" />
          </a-form-item>
          <a-form-item label="输出配置">
            <a-textarea v-model:value="form.outputConfig" :rows="5" placeholder="JSON格式输出配置" />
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
import { workspaceApi } from '@/api/workspace'
import { agentApi } from '@/api/agent'
import type { WorkspaceForm as WorkspaceFormType, AgentBinding } from '@/api/types'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const activeTab = ref('basic')
const submitting = ref(false)
const selectedAgents = ref<number[]>([])
const agentOptions = ref<any[]>([])
const agentBindings = ref<AgentBinding[]>([])

const form = reactive<WorkspaceFormType>({
  name: '', description: '', mode: 'ROUTING',
  dispatchRules: '', outputConfig: '', sharedContext: '', toolPermissions: '',
})

const bindingColumns = [
  { title: '智能体名称', dataIndex: 'agentName', key: 'agentName' },
  { title: '角色', key: 'role' },
  { title: '操作', key: 'action', width: 80 },
]

onMounted(async () => {
  const res = await agentApi.list({ page: 0, size: 100 })
  agentOptions.value = res.records || []

  if (isEdit.value) {
    const workspace = await workspaceApi.getById(Number(route.params.id))
    Object.assign(form, {
      name: workspace.name, description: workspace.description, mode: workspace.mode,
      dispatchRules: workspace.dispatchRules, outputConfig: workspace.outputConfig,
    })
    if (workspace.agentBindings) {
      try {
        const bindings = JSON.parse(workspace.agentBindings) as AgentBinding[]
        agentBindings.value = bindings
        selectedAgents.value = bindings.map((b) => b.agentId)
      } catch {}
    }
  }
})

const handleAgentChange = (ids: number[]) => {
  const existing = new Set(agentBindings.value.map((b) => b.agentId))
  for (const id of ids) {
    if (!existing.has(id)) {
      const agent = agentOptions.value.find((a: any) => a.id === id)
      agentBindings.value.push({ agentId: id, agentName: agent?.name || '', role: '' })
    }
  }
  agentBindings.value = agentBindings.value.filter((b) => ids.includes(b.agentId))
}

const removeAgent = (index: number) => {
  const removed = agentBindings.value.splice(index, 1)
  selectedAgents.value = selectedAgents.value.filter((id) => id !== removed[0].agentId)
}

const handleSubmit = async () => {
  submitting.value = true
  try {
    const data = { ...form, agentBindings: agentBindings.value }
    if (isEdit.value) {
      await workspaceApi.update(Number(route.params.id), data)
      message.success('更新成功')
    } else {
      await workspaceApi.create(data)
      message.success('创建成功')
    }
    router.push('/workspaces')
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

:deep(.ant-radio-button-wrapper) {
  border-radius: var(--radius-sm);
  margin-right: 8px;
  border: 2px solid var(--border-color);
  transition: all var(--transition-fast);
}

:deep(.ant-radio-button-wrapper:hover) {
  border-color: var(--primary-color);
  color: var(--primary-color);
}

:deep(.ant-radio-button-wrapper-checked) {
  border-color: var(--primary-color) !important;
  color: var(--primary-color) !important;
  box-shadow: 0 0 0 2px rgba(255, 159, 67, 0.15);
}

:deep(.ant-table) {
  border-radius: var(--radius-md);
  overflow: hidden;
}

:deep(.ant-tabs .ant-tabs-content-holder) {
  padding: 16px 0;
}
</style>
