const TOKEN_KEY = 'shopeasy_token'
const USER_KEY = 'shopeasy_user'

// 清理旧版本遗留在 localStorage 的会话，避免打开网页时自动进入上一个人的账号
localStorage.removeItem(TOKEN_KEY)
localStorage.removeItem(USER_KEY)

export function getToken(): string {
  return sessionStorage.getItem(TOKEN_KEY) ?? ''
}

export function setToken(token: string) {
  sessionStorage.setItem(TOKEN_KEY, token)
}

export function getStoredUser<T>(): T | null {
  const raw = sessionStorage.getItem(USER_KEY)
  if (!raw) {
    return null
  }
  try {
    return JSON.parse(raw) as T
  } catch {
    return null
  }
}

export function setStoredUser(user: unknown) {
  sessionStorage.setItem(USER_KEY, JSON.stringify(user))
}

export function clearSession() {
  sessionStorage.removeItem(TOKEN_KEY)
  sessionStorage.removeItem(USER_KEY)
}
