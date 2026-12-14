// 按商品编号请求商品详情
export async function getProduct(id) {
  const response = await fetch(`/api/products/${id}`)

  if (!response.ok) {
    throw new Error('HTTP状态码：' + response.status)
  }

  return response.json()
}
// 将分页、关键词及分类条件组装为查询参数并请求商品列表
export async function getProducts({
  pageNum,
  pageSize,
  keyword = '',
  categoryId = null
}) {
  const params = new URLSearchParams({
    pageNum: String(pageNum),
    pageSize: String(pageSize),
    keyword: keyword.trim()
  })
  if (categoryId !== null) {
    params.set('categoryId', String(categoryId))
  }
  const response = await fetch(`/api/products?${params}`)

  if (!response.ok) {
    throw new Error('HTTP状态码：' + response.status)
  }

  return response.json()
}
// 提交新增商品信息，当前接口成功后不返回商品编号
export async function createProduct(form) {
  const response = await fetch('/api/products', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify(form)
  })

  if (!response.ok) {
    const data = await response.json()
    throw new Error(data.message || '新增商品失败')
  }
}
// 提交商品名称、价格和分类的修改请求
export async function updateProduct(id, form) {
  const response = await fetch(`/api/products/${id}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      name: form.name,
      price: form.price,
      categoryId: form.categoryId
    })
  })

  if (!response.ok) {
    const data = await response.json()
    throw new Error(data.message || '修改商品失败')
  }
}
// 提交指定商品的上下架状态修改
export async function updateProductStatus(id, status) {
  const response = await fetch(`/api/products/${id}/status`, {
    method: 'PATCH',
    headers: {
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ status })
  })

  if (!response.ok) {
    const data = await response.json()
    throw new Error(data.message || '状态修改失败')
  }
}

// 将图片放入FormData，通过现有图片接口上传并返回图片地址
export async function uploadProductImage(id, file) {
  const form = new FormData()
  form.append('file', file)

  // 不手动设置 Content-Type，浏览器会为 multipart 请求生成 boundary。
  const response = await fetch(`/api/products/${id}/image`, {
    method: 'POST',
    body: form
  })

  if (!response.ok) {
    const data = await response.json().catch(() => null)
    throw new Error(data?.message || (
      response.status === 413 ? '商品图片不能超过2MB' : '图片上传失败'
    ))
  }

  return response.json()
}
