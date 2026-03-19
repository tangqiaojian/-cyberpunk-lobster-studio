async function parseJsonSafely(response) {
  try {
    return await response.json()
  } catch {
    return null
  }
}

export async function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)

  const response = await fetch('/api/conversions/image', {
    method: 'POST',
    body: formData
  })

  if (!response.ok) {
    const data = await parseJsonSafely(response)
    throw new Error(data?.message || '转换失败，请稍后再试。')
  }

  return response.blob()
}

export async function fetchHistory() {
  try {
    const response = await fetch('/api/conversions/history')
    if (!response.ok) {
      return []
    }
    return await response.json()
  } catch {
    return []
  }
}

export async function fetchHealth() {
  const response = await fetch('/api/conversions/health')
  if (!response.ok) {
    throw new Error('服务暂时不可用')
  }
  return response.json()
}
