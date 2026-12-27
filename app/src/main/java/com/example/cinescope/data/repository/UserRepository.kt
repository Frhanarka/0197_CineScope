package com.example.cinescope.data.repository

import com.example.cinescope.data.remote.ApiResult
import com.example.cinescope.data.remote.ApiService
import com.example.cinescope.data.remote.safeApiCall
import com.example.cinescope.data.remote.safeApiCallUnit
import com.example.cinescope.model.User
import com.example.cinescope.model.UserRequest

class UserRepository(private val api: ApiService) {

    /** REQ-USR-2 dan REQ-USR-5: cari berdasarkan nama atau email. */
    suspend fun list(search: String?): ApiResult<List<User>> = safeApiCall { api.users(search) }

    /** REQ-USR-1 */
    suspend fun create(nama: String, email: String, password: String, role: String): ApiResult<User> =
        safeApiCall { api.createUser(UserRequest(nama, email, role, password)) }

    /** REQ-USR-3: password boleh null (tidak diubah). */
    suspend fun update(id: Int, nama: String, email: String, role: String, password: String?): ApiResult<User> =
        safeApiCall { api.updateUser(id, UserRequest(nama, email, role, password)) }

    /** REQ-USR-4: server menolak penghapusan akun sendiri. */
    suspend fun delete(id: Int): ApiResult<Unit> = safeApiCallUnit { api.deleteUser(id) }
}
