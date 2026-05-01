import request from './request'
import type { Agent, AgentForm, PageResult, ChatMessage } from './types'

export const agentApi = {
  list(params: { page?: number; size?: number; keyword?: string }) {
    return request.get<unknown, PageResult<Agent>>('/v1/agents', { params })
  },

  getById(id: number) {
    return request.get<unknown, Agent>(`/v1/agents/${id}`)
  },

  create(data: AgentForm) {
    return request.post<unknown, Agent>('/v1/agents', data)
  },

  update(id: number, data: AgentForm) {
    return request.put<unknown, Agent>(`/v1/agents/${id}`, data)
  },

  copy(id: number) {
    return request.post<unknown, Agent>(`/v1/agents/${id}/copy`)
  },

  delete(id: number) {
    return request.delete(`/v1/agents/${id}`)
  },

  toggleStatus(id: number) {
    return request.post(`/v1/agents/${id}/toggle-status`)
  },

  run(id: number, input: string, threadId?: string) {
    return request.post<unknown, any>(`/v1/agents/${id}/run`, null, {
      params: { input, threadId },
    })
  },

  getChatHistory(threadId: string) {
    return request.get<unknown, ChatMessage[]>(`/v1/agents/chat-history/${threadId}`)
  },

  async *stream(id: number, input: string, threadId?: string): AsyncGenerator<{ event: string; data: string }, void, void> {
    const params = new URLSearchParams()
    params.append('input', input)
    if (threadId) params.append('threadId', threadId)

    const url = `/api/v1/agents/${id}/stream?${params.toString()}`
    const response = await fetch(url)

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
}
