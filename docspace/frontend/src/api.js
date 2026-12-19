// All backend calls go through this file.
const BASE_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
const TOKEN_KEY = 'docspace_token'
const USER_KEY = 'docspace_user'

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  getUser: () => {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY))
    } catch {
      return null
    }
  },
  set: (token, user) => {
    localStorage.setItem(TOKEN_KEY, token)
    localStorage.setItem(USER_KEY, JSON.stringify(user))
  },
  clear: () => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  },
}

export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.status = status
  }
}

async function request(path, { method = 'GET', body, formData } = {}) {
  const headers = {}
  const token = tokenStore.get()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body !== undefined) headers['Content-Type'] = 'application/json'

  let res
  try {
    res = await fetch(`${BASE_URL}${path}`, {
      method,
      headers,
      body: formData ?? (body !== undefined ? JSON.stringify(body) : undefined),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Check that the backend is running.')
  }

  if (res.status === 401 && token) {
    // Token expired or invalid: send the user back to login.
    tokenStore.clear()
    window.dispatchEvent(new Event('docspace:logout'))
  }
  if (!res.ok) {
    let message = `Request failed (${res.status})`
    try {
      const data = await res.json()
      if (data.message) message = data.message
    } catch {
      /* no JSON body */
    }
    throw new ApiError(res.status, message)
  }
  if (res.status === 204) return null
  return res.json()
}

export const api = {
  register: (name, email, password) => request('/api/auth/register', { method: 'POST', body: { name, email, password } }),
  login: (email, password) => request('/api/auth/login', { method: 'POST', body: { email, password } }),

  listDocuments: (q) => request(`/api/documents${q ? `?q=${encodeURIComponent(q)}` : ''}`),
  getDocument: (id) => request(`/api/documents/${id}`),
  createDocument: (title, content) => request('/api/documents', { method: 'POST', body: { title, content } }),
  updateDocument: (id, title, content) => request(`/api/documents/${id}`, { method: 'PUT', body: { title, content } }),
  renameDocument: (id, title) => request(`/api/documents/${id}/rename`, { method: 'PUT', body: { title } }),
  deleteDocument: (id) => request(`/api/documents/${id}`, { method: 'DELETE' }),

  listShares: (id) => request(`/api/documents/${id}/shares`),
  shareDocument: (id, email, permission) => request(`/api/documents/${id}/share`, { method: 'POST', body: { email, permission } }),
  removeShare: (id, userId) => request(`/api/documents/${id}/share/${userId}`, { method: 'DELETE' }),

  uploadDocument: (file) => {
    const formData = new FormData()
    formData.append('file', file)
    return request('/api/documents/upload', { method: 'POST', formData })
  },
}
