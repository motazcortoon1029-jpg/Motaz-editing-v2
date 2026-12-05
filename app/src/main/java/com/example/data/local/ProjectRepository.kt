package com.example.data.local

import com.example.data.model.VideoProject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class ProjectRepository(
    private val dao: ProjectDao,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    fun observeProjects(): Flow<List<VideoProject>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain(json) } }

    suspend fun getProject(id: String): VideoProject? =
        dao.getById(id)?.toDomain(json)

    suspend fun saveProject(project: VideoProject) {
        dao.upsert(ProjectEntity.fromDomain(project.copy(updatedAtMs = System.currentTimeMillis()), json))
    }

    suspend fun deleteProject(id: String) {
        dao.deleteById(id)
    }
}
