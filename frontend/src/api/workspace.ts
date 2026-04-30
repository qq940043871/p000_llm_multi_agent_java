import request from './request'
import type { Workspace, WorkspaceForm, PageResult, TaskExecution } from './types'

export const workspaceApi = {
  list(params: { page?: number; size?: number }) {
    return request.get<unknown, PageResult<Workspace>>('/v1/workspaces', { params })
  },

  getById(id: number) {
    return request.get<unknown, Workspace>(`/v1/workspaces/${id}`)
  },

  create(data: WorkspaceForm) {
    return request.post<unknown, Workspace>('/v1/workspaces', data)
  },

  update(id: number, data: WorkspaceForm) {
    return request.put<unknown, Workspace>(`/v1/workspaces/${id}`, data)
  },

  delete(id: number) {
    return request.delete(`/v1/workspaces/${id}`)
  },

  executeTask(data: { workspaceId: number; threadId?: string; input: string }) {
    return request.post<unknown, any>('/v1/workspaces/execute', data)
  },

  listExecutions(workspaceId: number, params: { page?: number; size?: number }) {
    return request.get<unknown, PageResult<TaskExecution>>(
      `/v1/workspaces/${workspaceId}/executions`,
      { params },
    )
  },

  getExecution(executionId: number) {
    return request.get<unknown, TaskExecution>(`/v1/workspaces/executions/${executionId}`)
  },

  getStats(workspaceId: number) {
    return request.get<unknown, any>(`/v1/workspaces/${workspaceId}/stats`)
  },
}
