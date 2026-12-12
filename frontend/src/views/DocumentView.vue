<template>
    <div class="document-page">
        <div class="page-header">
            <div>
                <h2>个人知识库</h2>
                <p>管理你的知识文档，构建专属 AI 知识库</p>
            </div>

            <el-upload
                :show-file-list="false"
                :http-request="handleUpload"
                accept=".pdf,.txt"
            >
                <el-button type="primary" :loading="uploading">
                    上传文档
                </el-button>
            </el-upload>
        </div>

        <div class="document-card">
            <div class="card-header">
                <h3>我的文档</h3>
                <el-button @click="loadDocuments" :loading="loading">
                    刷新
                </el-button>
            </div>

            <el-table :data="documents" v-loading="loading" style="width: 100%">
                <el-table-column
                    prop="originalFilename"
                    label="文件名称"
                    min-width="220"
                />

                <el-table-column
                    prop="fileType"
                    label="类型"
                    width="100"
                />

                <el-table-column label="文件大小" width="120">
                    <template #default="{ row }">
                        {{ formatSize(row.fileSize) }}
                    </template>
                </el-table-column>

                <el-table-column label="处理状态" width="130">
                    <template #default="{ row }">
                        <el-tag :type="statusType(row.status)">
                            {{ statusText(row.status) }}
                        </el-tag>
                    </template>
                </el-table-column>

                <el-table-column
                    label="操作"
                    width="150"
                    align="center"
                >
                    <template #default="{ row }">
                        <div
                            class="action-buttons"
                            :class="{ 'single-action': row.status === 2 }"
                        >
                            <el-button
                                v-if="row.status !== 2"
                                type="primary"
                                link
                                size="small"
                                @click="processDocument(row)"
                                :loading="processingId === row.id"
                            >
                                重新处理
                            </el-button>

                            <el-button
                                type="danger"
                                link
                                size="small"
                                @click="deleteDocument(row)"
                                :loading="deletingId === row.id"
                            >
                                删除
                            </el-button>
                        </div>
                    </template>
                </el-table-column>
            </el-table>

            <el-empty
                v-if="!loading && documents.length === 0"
                description="还没有上传文档"
            />
        </div>
    </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
    getDocumentList,
    uploadDocument
} from '../api/document'

// 统一请求方法：自动携带 JWT
import { request } from '../api/request'

const documents = ref([])
const loading = ref(false)
const uploading = ref(false)
const processingId = ref(null)
const deletingId = ref(null)

// 获取文档列表
async function loadDocuments() {
    loading.value = true

    try {
        const response = await getDocumentList()

        if (!response.ok) {
            throw new Error('获取文档列表失败')
        }

        documents.value = await response.json()

    } catch (error) {
        ElMessage.error(error.message || '获取文档列表失败')

    } finally {
        loading.value = false
    }
}

// 上传文档并自动处理
async function handleUpload(options) {
    uploading.value = true

    try {
        // 1. 上传文件
        const response = await uploadDocument(options.file)

        if (!response.ok) {
            const errorText = await response.text()
            throw new Error(errorText || '上传失败')
        }

        // 后端返回新创建的文档对象
        const document = await response.json()

        ElMessage.success('上传成功，开始自动处理文档')

        // 2. 刷新列表
        await loadDocuments()

        // 3. 自动执行解析、分块、向量化
        await processDocument(document)

    } catch (error) {
        ElMessage.error(error.message || '文档上传或处理失败')
        await loadDocuments()

    } finally {
        uploading.value = false
    }
}

// 处理文档：后端统一执行解析 -> 分块 -> 向量化
async function processDocument(row) {
    processingId.value = row.id

    try {
        const response = await request(`/api/documents/${row.id}/process`, {
            method: 'POST'
        })

        if (!response.ok) {
            const errorText = await response.text()
            throw new Error(errorText || '文档处理失败')
        }

        const document = await response.json()

        if (document.status !== 2) {
            throw new Error('文档处理未完成')
        }

        ElMessage.success('文档处理完成，已加入知识库')

    } catch (error) {
        ElMessage.error(error.message || '文档处理失败')

    } finally {
        processingId.value = null
        await loadDocuments()
    }
}

// 删除文档
async function deleteDocument(row) {
    try {
        await ElMessageBox.confirm(
            `确定要删除文档「${row.originalFilename}」吗？删除后，其文本块和向量数据也会一并删除，无法恢复。`,
            '删除确认',
            {
                confirmButtonText: '确定删除',
                cancelButtonText: '取消',
                type: 'warning'
            }
        )

        deletingId.value = row.id

        // 使用统一 request，自动携带 JWT
        const response = await request(`/api/documents/${row.id}`, {
            method: 'DELETE'
        })

        if (!response.ok) {
            const errorText = await response.text()
            throw new Error(errorText || '删除失败')
        }

        ElMessage.success('文档删除成功')
        await loadDocuments()

    } catch (error) {
        if (error === 'cancel' || error === 'close') {
            return
        }

        ElMessage.error(error.message || '文档删除失败')

    } finally {
        deletingId.value = null
    }
}

// 文件大小格式化
function formatSize(size) {
    if (!size) return '0 B'

    if (size < 1024) {
        return `${size} B`
    }

    if (size < 1024 * 1024) {
        return `${(size / 1024).toFixed(2)} KB`
    }

    return `${(size / 1024 / 1024).toFixed(2)} MB`
}

// 状态文本
function statusText(status) {
    const map = {
        0: '待处理',
        1: '处理中',
        2: '处理完成',
        3: '处理失败'
    }

    return map[status] || '未知状态'
}

// 状态颜色
function statusType(status) {
    const map = {
        0: 'info',
        1: 'warning',
        2: 'success',
        3: 'danger'
    }

    return map[status] || 'info'
}

// 时间格式化
function formatDate(date) {
    if (!date) return '-'

    return new Date(date).toLocaleString('zh-CN')
}

onMounted(() => {
    loadDocuments()
})
</script>

<style scoped>
.document-page {
    padding: 32px;
    min-height: 100vh;
    width: 100%;
    background: #f5f7fa;
}

.page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 28px;
}

.page-header h2 {
    margin: 0 0 8px;
    font-size: 24px;
    color: #303133;
}

.page-header p {
    margin: 0;
    color: #909399;
    font-size: 14px;
}

.document-card {
    background: white;
    padding: 24px;
    border-radius: 12px;
}

.card-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 20px;
}

.card-header h3 {
    margin: 0;
    font-size: 18px;
}

.action-buttons {
    display: flex;
    justify-content: flex-end;
    align-items: center;
    gap: 12px;
}

.action-buttons.single-action {
    justify-content: center;
}
</style>