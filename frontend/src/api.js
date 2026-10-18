const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'

export async function apiRequest(path, { method = 'GET', body, token } = {}) {
  const headers = new Headers()
  if (body !== undefined) headers.set('Content-Type', 'application/json')
  if (token) headers.set('Authorization', `Bearer ${token}`)

  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new Error(`Cannot reach the SkillBridge API at ${API_BASE_URL}. Start the Spring Boot backend and try again.`)
  }

  const responseText = await response.text()
  let data = null
  if (responseText) {
    try {
      data = JSON.parse(responseText)
    } catch {
      data = responseText
    }
  }

  if (!response.ok) {
    if (response.status === 401 && token) {
      window.dispatchEvent(new Event('skillbridge:unauthorized'))
    }
    const fallbackMessage = response.status === 401
      ? token
        ? 'Your session expired. Sign in again to continue.'
        : 'Invalid username or password.'
      : response.status === 403
        ? 'This request is not allowed.'
        : response.status === 404
          ? 'The requested record could not be found.'
          : response.status >= 500
            ? 'The server could not complete this request. Try again shortly.'
            : `Request failed (${response.status})`
    const message =
      typeof data === 'string'
        ? data
        : data?.detail || data?.message || data?.title || fallbackMessage
    const error = new Error(message)
    error.status = response.status
    throw error
  }

  return data
}
