package com.wordbeautiful.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class AuthUser(val id: String, val email: String, val accessToken: String)

data class Doc(val id: String, val title: String, val content: String, val updatedAt: String)

object SupabaseClient {

    private fun conn(path: String, method: String, token: String? = null): HttpURLConnection {
        val url = URL(SupabaseConfig.URL + path)
        val c = url.openConnection() as HttpURLConnection
        c.requestMethod = method
        c.setRequestProperty("apikey", SupabaseConfig.ANON_KEY)
        c.setRequestProperty("Content-Type", "application/json")
        if (token != null) c.setRequestProperty("Authorization", "Bearer $token")
        c.connectTimeout = 15000
        c.readTimeout = 15000
        return c
    }

    private fun read(c: HttpURLConnection): String {
        val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
        return stream?.bufferedReader()?.use { it.readText() } ?: ""
    }

    suspend fun signUp(email: String, password: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/auth/v1/signup", "POST")
            val body = JSONObject().put("email", email).put("password", password).toString()
            c.doOutput = true
            OutputStreamWriter(c.outputStream).use { it.write(body) }
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Signup failed: $res")
            val json = JSONObject(res)
            val user = json.getJSONObject("user")
            val token = json.optString("access_token", "")
            AuthUser(user.getString("id"), user.optString("email", email), token)
        }
    }

    suspend fun signIn(email: String, password: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/auth/v1/token?grant_type=password", "POST")
            val body = JSONObject().put("email", email).put("password", password).toString()
            c.doOutput = true
            OutputStreamWriter(c.outputStream).use { it.write(body) }
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Signin failed: $res")
            val json = JSONObject(res)
            val user = json.getJSONObject("user")
            AuthUser(user.getString("id"), user.optString("email", email), json.getString("access_token"))
        }
    }

    suspend fun getDoc(token: String, id: String): Result<Doc> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/rest/v1/documents?id=eq.$id&select=*", "GET", token)
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Get failed: $res")
            val arr = JSONArray(res)
            if (arr.length() == 0) throw Exception("Not found")
            val o = arr.getJSONObject(0)
            Doc(o.getString("id"), o.optString("title", "Untitled"), o.optString("content", ""), o.optString("updated_at", ""))
        }
    }

    suspend fun listDocs(token: String, userId: String): Result<List<Doc>> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/rest/v1/documents?user_id=eq.$userId&select=*&order=updated_at.desc", "GET", token)
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("List failed: $res")
            val arr = JSONArray(res)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Doc(
                    id = o.getString("id"),
                    title = o.optString("title", "Untitled"),
                    content = o.optString("content", ""),
                    updatedAt = o.optString("updated_at", "")
                )
            }
        }
    }

    suspend fun createDoc(token: String, userId: String, title: String, content: String): Result<Doc> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/rest/v1/documents", "POST", token)
            c.setRequestProperty("Prefer", "return=representation")
            val body = JSONObject().put("user_id", userId).put("title", title).put("content", content).toString()
            c.doOutput = true
            OutputStreamWriter(c.outputStream).use { it.write(body) }
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Create failed: $res")
            val arr = JSONArray(res)
            val o = arr.getJSONObject(0)
            Doc(o.getString("id"), o.optString("title", title), o.optString("content", content), o.optString("updated_at", ""))
        }
    }

    suspend fun updateDoc(token: String, id: String, title: String, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/rest/v1/documents?id=eq.$id", "PATCH", token)
            val body = JSONObject().put("title", title).put("content", content).put("updated_at", java.time.Instant.now().toString()).toString()
            c.doOutput = true
            OutputStreamWriter(c.outputStream).use { it.write(body) }
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Update failed: $res")
        }
    }

    suspend fun deleteDoc(token: String, id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val c = conn("/rest/v1/documents?id=eq.$id", "DELETE", token)
            val res = read(c)
            if (c.responseCode !in 200..299) throw Exception("Delete failed: $res")
        }
    }
}
