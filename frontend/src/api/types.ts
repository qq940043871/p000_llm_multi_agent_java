export interface R<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface Agent {
  id: number
  name: string
  description: string
  persona: string
  icon: string
  type: string
  provider: string
  modelName: string
  mcpConfigId: string
  temperature: number
  maxTokens: number
  systemPrompt: string
  toolIds: string
  skillIds: string
  memoryType: string
  maxIterations: number
  hooksConfig: string
  version: string
  isDefault: boolean
  status: string
  createdAt: string
  updatedAt: string
}

export interface AgentForm {
  name: string
  description?: string
  persona?: string
  icon?: string
  type?: string
  provider?: string
  modelName?: string
  mcpConfigId?: string
  temperature?: number
  maxTokens?: number
  systemPrompt?: string
  toolIds?: number[]
  skillIds?: string[]
  memoryType?: string
  maxIterations?: number
  hooksConfig?: string
}

export interface Tool {
  id: number
  name: string
  description: string
  functionName: string
  toolType: string
  category: string
  inputSchema: string
  outputSchema: string
  implementation: string
  provider: string
  version: string
  bindCount: number
  status: string
  createdAt: string
  updatedAt: string
}

export interface ToolForm {
  name: string
  description?: string
  functionName?: string
  toolType?: string
  category?: string
  inputSchema?: string
  outputSchema?: string
  implementation?: string
  scriptContent?: string
  httpUrl?: string
  httpMethod?: string
  httpHeaders?: string
  contextConfig?: string
  provider?: string
}

export interface McpConfig {
  id: number
  name: string
  description: string
  provider: string
  apiKeyRef: string
  baseUrl: string
  parameters: string
  rateLimitConfig: string
  extraConfig: string
  enabled: boolean
  status: string
  createdAt: string
  updatedAt: string
}

export interface McpConfigForm {
  name: string
  description?: string
  provider?: string
  apiKeyRef?: string
  baseUrl?: string
  parameters?: string
  rateLimitConfig?: string
  extraConfig?: string
  enabled?: boolean
}

export interface AgentBinding {
  agentId: number
  agentName?: string
  role?: string
  provider?: string
  modelName?: string
}

export interface Workspace {
  id: number
  name: string
  description: string
  mode: string
  agentBindings: string
  dispatchRules: string
  outputConfig: string
  sharedContext: string
  toolPermissions: string
  isDefault: boolean
  status: string
  createdAt: string
  updatedAt: string
  localPath?: string
}

export interface WorkspaceForm {
  name: string
  description?: string
  mode?: string
  agentBindings?: AgentBinding[]
  dispatchRules?: string
  outputConfig?: string
  sharedContext?: string
  toolPermissions?: string
  localPath?: string
}

export interface TaskExecution {
  id: number
  threadId: string
  workspaceId: number
  workspaceName: string
  input: string
  output: string
  executionStatus: string
  executionTrace: string
  agentTraces: string
  toolCallLogs: string
  durationMs: number
  createdAt: string
}

export interface ChatMessage {
  id: number
  threadId: string
  agentId: number
  messageType: string
  content: string
  toolCalls: string
  toolResults: string
  thinking: string
  tokenCount: number
  modelName: string
  latencyMs: number
  createdAt: string
}
