// 请求全部商品分类列表
export async function getCategories() {
  const response = await fetch('/api/categories')

  if (!response.ok) {
    throw new Error('分类加载失败')
  }

  return response.json()
}
// 提交分类名称，创建新商品分类
export async function createCategory(name) {
  const response = await fetch('/api/categories', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ name })
  })

  if (!response.ok) {
    const data = await response.json()
    throw new Error(data.message || '新增分类失败')
  }
}

export async function deleteCategory(id) {
  const response = await fetch(`/api/categories/${encodeURIComponent(id)}`, {
    method: 'DELETE'
  })

  if (!response.ok) {
    const data = await response.json().catch(() => null)
    throw new Error(data?.message || '删除分类失败')
  }
}