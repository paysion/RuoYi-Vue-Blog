export interface PageDomain {
  pageNum?: number
  pageSize?: number
  orderByColumn?: string
  isAsc?: string
  reasonable?: boolean
  params?: Record<string, unknown>
}

export interface BaseEntity {
  createBy?: string
  createTime?: string
  updateBy?: string
  updateTime?: string
  remark?: string
}

export interface AjaxResult<T = unknown> {
  code: number
  msg: string
  data: T
}

export interface TableDataInfo<T = unknown> {
  code: number
  msg: string
  rows: T
  total: number
}

export interface TreeSelect {
  id: number | string
  label: string
  children?: TreeSelect[]
}
