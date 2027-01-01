package io.koraframework.http.client.symbol.processor.parameters

import io.koraframework.http.client.common.request.HttpClientParameterWriter
import io.koraframework.http.client.symbol.processor.AbstractHttpClientTest
import io.koraframework.http.common.cookie.Cookie
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.kotlin.argThat
import org.mockito.kotlin.verify

class HttpClientCookieParametersTest : AbstractHttpClientTest() {

    @Test
    fun testCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: String)
            }
            
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", "test1")
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", "test2")
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=test2" })
    }

    @Test
    fun testIntParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: Int)
            }
            
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", 10)
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=10" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", 20)
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=20" })
    }

    @Test
    fun testListCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: List<String>)
            }
            
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf("test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf("test1", "test2"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("some-cookie-param=test1", "some-cookie-param=test2") })
    }

    @Test
    fun testIntListCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: List<Int>)
            }
            
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf(10))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=10" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf(10, 20))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("some-cookie-param=10", "some-cookie-param=20") })
    }

    @Test
    fun testSetCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: Set<String>)
            }
            
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", linkedSetOf("test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", linkedSetOf("test10", "test20"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("some-cookie-param=test10", "some-cookie-param=test20") })
    }

    @Test
    fun testMapCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie params: Map<String, String>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "c1=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1", "c2" to "test2"))
        verify(httpClient).execute(argThat { it ->  it.headers().getAll("Cookie")?.toSet() == setOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testMapCookieParamWithConverter() {
        val client = compile(listOf<Any>(HttpClientParameterWriter<Any> { it.toString() }), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie params: Map<String, Any>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "c1=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1", "c2" to "test2"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie")?.toSet() == setOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testMapCookieParamNullable() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie params: Map<String, String?>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "c1=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1", "c2" to "test2"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie")?.toSet() == setOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testMapCookieParamWithConverterNullable() {
        val client = compile(listOf<Any>(HttpClientParameterWriter<Any> { it.toString() }), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie params: Map<String, Any?>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "c1=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to "test1", "c2" to "test2"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie")?.toSet() == setOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testHttpCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie params: io.koraframework.http.common.cookie.Cookie)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", Cookie.of("c1", "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "c1=test1" })

        Mockito.reset(httpClient)
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", Cookie.of("c1", "test1"))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie")?.toSet() == setOf("c1=test1") })
    }

    @Test
    fun testTypealiasCookieParam() {
        val client = compile(listOf<Any>(), """
            typealias CookieValue = String
            
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie("some-cookie-param") hParam: CookieValue)
            }
            """.trimIndent())
        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", "test1")
        verify(httpClient).execute(argThat { it -> it.headers().getFirst("Cookie") == "some-cookie-param=test1" })
    }

    @Test
    fun testListOfHttpCookieParam() {
        val client = compile(listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie cookies: List<io.koraframework.http.common.cookie.Cookie>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf(Cookie.of("c1", "test1"), Cookie.of("c2", "test2")))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testMapOfHttpCookieParamWithConverter() {
        val client = compile(listOf<Any>(HttpClientParameterWriter<Cookie> { it.value() }), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie cookies: Map<String, io.koraframework.http.common.cookie.Cookie>)
            }
            """.trimIndent())

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", mapOf("c1" to Cookie.of("name", "test1")))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("c1=test1") })
    }

    @Test
    fun testListOfMapCookieParam() {
        val client = compile(
            listOf<Any>(), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie cookies: List<Map<String, String>>)
            }
            """.trimIndent()
        )

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf(mapOf("c1" to "test1"), mapOf("c2" to "test2")))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("c1=test1", "c2=test2") })
    }

    @Test
    fun testListOfMapCookieParamWithConverter() {
        val client = compile(
            listOf<Any>(HttpClientParameterWriter<java.math.BigInteger> { "v$it" }), """
            @HttpClient
            interface TestClient {
              @HttpRoute(method = "POST", path = "/test")
              fun request(@Cookie cookies: List<Map<String, java.math.BigInteger>>)
            }
            """.trimIndent()
        )

        onRequest("POST", "http://test-url:8080/test") { rs -> rs }
        client.invoke<Unit>("request", listOf(mapOf("c1" to java.math.BigInteger.ONE)))
        verify(httpClient).execute(argThat { it -> it.headers().getAll("Cookie") == listOf("c1=v1") })
    }
}
