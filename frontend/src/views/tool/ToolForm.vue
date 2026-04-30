<template>
  <div>
    <a-page-header :title="isEdit ? '编辑工具' : '创建工具'" @back="router.back()" />

    <a-form :model="form" :label-col="{ span: 4 }" :wrapper-col="{ span: 16 }" @finish="handleSubmit">
      <a-form-item label="名称" name="name" :rules="[{ required: true, message: '请输入名称' }]">
        <a-input v-model:value="form.name" placeholder="工具名称" />
      </a-form-item>
      <a-form-item label="描述">
        <a-textarea v-model:value="form.description" :rows="3" placeholder="工具描述" />
      </a-form-item>
      <a-form-item label="函数名">
        <a-input v-model:value="form.functionName" placeholder="函数名称" />
      </a-form-item>
      <a-form-item label="工具类型">
        <a-radio-group v-model:value="form.toolType">
          <a-radio-button value="FUNCTION">函数工具</a-radio-button>
          <a-radio-button value="HTTP">HTTP工具</a-radio-button>
          <a-radio-button value="SCRIPT">脚本工具</a-radio-button>
        </a-radio-group>
      </a-form-item>

      <a-form-item v-if="form.toolType === 'FUNCTION'" label="实现代码">
        <a-textarea v-model:value="form.implementation" :rows="8" placeholder="函数实现代码" />
      </a-form-item>

      <a-form-item v-if="form.toolType === 'HTTP'">
        <template #label>HTTP配置</template>
        <a-row :gutter="8">
          <a-col :span="4">
            <a-select v-model:value="form.httpMethod" placeholder="方法">
              <a-select-option value="GET">GET</a-select-option>
              <a-select-option value="POST">POST</a-select-option>
              <a-select-option value="PUT">PUT</a-select-option>
              <a-select-option value="DELETE">DELETE</a-select-option>
            </a-select>
          </a-col>
          <a-col :span="20">
            <a-input v-model:value="form.httpUrl" placeholder="请求URL" />
          </a-col>
        </a-row>
      </a-form-item>

      <a-form-item v-if="form.toolType === 'HTTP'" label="请求头">
        <a-textarea v-model:value="form.httpHeaders" :rows="3" placeholder="JSON格式请求头" />
      </a-form-item>

      <a-form-item v-if="form.toolType === 'SCRIPT'" label="脚本内容">
        <a-textarea v-model:value="form.scriptContent" :rows="10" placeholder="脚本代码" />
      </a-form-item>

      <a-form-item label="入参Schema">
        <a-textarea v-model:value="form.inputSchema" :rows="5" placeholder="JSON Schema 格式入参定义" />
      </a-form-item>

      <a-form-item label="出参Schema">
        <a-textarea v-model:value="form.outputSchema" :rows="5" placeholder="JSON Schema 格式出参定义" />
      </a-form-item>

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
import { toolApi } from '@/api/tool'
import type { ToolForm as ToolFormType } from '@/api/types'

const router = useRouter()
const route = useRoute()
const isEdit = computed(() => !!route.params.id)
const submitting = ref(false)

const form = reactive<ToolFormType>({
  name: '',
  description: '',
  functionName: '',
  toolType: 'FUNCTION',
  inputSchema: '',
  outputSchema: '',
  implementation: '',
  scriptContent: '',
  httpUrl: '',
  httpMethod: 'GET',
  httpHeaders: '',
})

onMounted(async () => {
  if (isEdit.value) {
    const tool = await toolApi.getById(Number(route.params.id))
    Object.assign(form, {
      name: tool.name,
      description: tool.description,
      functionName: tool.functionName,
      toolType: tool.toolType,
      inputSchema: tool.inputSchema,
      outputSchema: tool.outputSchema,
      implementation: tool.implementation,
    })
  }
})

const handleSubmit = async () => {
  submitting.value = true
  try {
    if (isEdit.value) {
      await toolApi.update(Number(route.params.id), form)
      message.success('更新成功')
    } else {
      await toolApi.create(form)
      message.success('创建成功')
    }
    router.push('/tools')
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
</style>
