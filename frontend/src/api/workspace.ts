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

  async *executeTaskStream(data: { workspaceId: number; threadId?: string; input: string }): AsyncGenerator<{ event: string; data: string }, void, void> {
    const response = await fetch('/api/v1/workspaces/execute/stream', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data),
    })

    if (!response.ok) {
      throw new Error('Stream request failed')
    }

    const reader = response.body?.getReader()
    if (!reader) {
      throw new Error('No reader available')
    }

    const decoder = new TextDecoder()
    let buffer = ''

    try {
      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        const parts = buffer.split('\n\n')
        buffer = parts.pop() || ''

        for (const part of parts) {
          if (!part.trim()) continue
          let event = 'message'
          let data = ''
          for (const line of part.split('\n')) {
            if (line.startsWith('event:')) {
              event = line.slice(6).trim()
            } else if (line.startsWith('data:')) {
              data = line.slice(5).trim()
            }
          }
          if (data) {
            yield { event, data }
          }
        }
      }

      if (buffer.trim()) {
        let event = 'message'
        let data = ''
        for (const line of buffer.split('\n')) {
          if (line.startsWith('event:')) {
            event = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            data = line.slice(5).trim()
          }
        }
        if (data) {
          yield { event, data }
        }
      }
    } finally {
      reader.releaseLock()
    }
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
