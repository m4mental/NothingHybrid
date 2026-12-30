package io.github.nothinghybrid.core

import java.lang.reflect.Constructor
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * Reflection utilities tailored for libxposed API 101/102 (which intentionally omits XposedHelpers).
 */
object ReflectHelper {

    fun findClassOrNull(name: String, classLoader: ClassLoader): Class<*>? =
        runCatching { Class.forName(name, false, classLoader) }.getOrNull()

    fun findMethodOrNull(
        clazz: Class<*>,
        name: String,
        vararg paramTypes: Class<*>,
    ): Method? {
        var current: Class<*>? = clazz
        while (current != null) {
            runCatching {
                val m = current.getDeclaredMethod(name, *paramTypes)
                if (!Modifier.isAbstract(m.modifiers) && !Modifier.isNative(m.modifiers)) {
                    m.isAccessible = true
                    return m
                }
            }
            current = current.superclass
        }
        return null
    }

    fun findConstructorOrNull(
        clazz: Class<*>,
        vararg paramTypes: Class<*>,
    ): Constructor<*>? = runCatching {
        clazz.getDeclaredConstructor(*paramTypes).apply { isAccessible = true }
    }.getOrNull()

    fun findFieldOrNull(clazz: Class<*>, name: String): Field? {
        var current: Class<*>? = clazz
        while (current != null) {
            runCatching {
                return current.getDeclaredField(name).apply { isAccessible = true }
            }
            current = current.superclass
        }
        return null
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> getFieldValueOrNull(instance: Any?, fieldName: String): T? {
        val target = instance ?: return null
        val field = findFieldOrNull(target.javaClass, fieldName) ?: return null
        return runCatching { field.get(target) as? T }.getOrNull()
    }
}
