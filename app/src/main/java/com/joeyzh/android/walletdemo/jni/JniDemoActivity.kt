package com.joeyzh.android.walletdemo.jni

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.joeyzh.android.walletdemo.R

/**
 * JNI Demo Activity
 * 展示 JNI 基本数据类型、字符串、数组等操作
 */
class JniDemoActivity : AppCompatActivity() {

    private lateinit var tvResult: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_jni_demo)

        tvResult = findViewById(R.id.tvResult)

        // 基本数据类型测试
        findViewById<Button>(R.id.btnAdd).setOnClickListener {
            val a = 10
            val b = 20
            val result = add(a, b)
            appendResult("$a + $b = $result")
        }

        findViewById<Button>(R.id.btnMultiplyDouble).setOnClickListener {
            val a = 3.5
            val b = 2.0
            val result = multiplyDouble(a, b)
            appendResult("$a * $b = $result")
        }

        findViewById<Button>(R.id.btnCircleArea).setOnClickListener {
            val radius = 5.0
            val area = calculateCircleArea(radius)
            appendResult("圆面积 (r=$radius) = $area")
        }

        findViewById<Button>(R.id.btnIsPrime).setOnClickListener {
            val number = 17
            val isPrime = isPrime(number)
            appendResult("$number ${if (isPrime) "是" else "不是"}质数")
        }

        // 字符串测试
        findViewById<Button>(R.id.btnHello).setOnClickListener {
            val name = "Android"
            val greeting = hello(name)
            appendResult(greeting)
        }

        findViewById<Button>(R.id.btnReverse).setOnClickListener {
            val input = "Hello JNI"
            val reversed = reverseString(input)
            appendResult("反转：'$input' -> '$reversed'")
        }

        findViewById<Button>(R.id.btnUpperCase).setOnClickListener {
            val input = "hello world"
            val upper = toUpperCase(input)
            appendResult("大写：'$input' -> '$upper'")
        }

        // 数组测试
        findViewById<Button>(R.id.btnMultiplyArray).setOnClickListener {
            val array = intArrayOf(1, 2, 3, 4, 5)
            val factor = 2
            val result = multiplyArray(array, factor)
            appendResult("数组乘以 $factor: ${array.joinToString()} -> ${result.joinToString()}")
        }

        findViewById<Button>(R.id.btnSumArray).setOnClickListener {
            val array = intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
            val sum = sumArray(array)
            appendResult("数组和：${array.joinToString()} = $sum")
        }

        findViewById<Button>(R.id.btnSortArray).setOnClickListener {
            val array = intArrayOf(5, 2, 8, 1, 9, 3, 7, 4, 6)
            val sorted = sortArray(array)
            appendResult("排序：${array.joinToString()} -> ${sorted.joinToString()}")
        }

        // 其他测试
        findViewById<Button>(R.id.btnIsVowel).setOnClickListener {
            val chars = listOf('a', 'b', 'e', 'z', 'o')
            val results = chars.map { c -> "$c:${if (isVowel(c)) "元音" else "非元音"}" }
            appendResult("元音判断：${results.joinToString()}")
        }

        findViewById<Button>(R.id.btnMaxOfTwo).setOnClickListener {
            val a = 25
            val b = 42
            val max = maxOfTwo(a, b)
            appendResult("max($a, $b) = $max")
        }

        findViewById<Button>(R.id.btnFactorial).setOnClickListener {
            val n = 5
            val result = factorial(n)
            appendResult("$n! = $result")
        }

        // 清空按钮
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            tvResult.text = ""
        }
    }

    private fun appendResult(text: String) {
        tvResult.append(text + "\n\n")
    }

    // ==================== Native 方法声明 ====================

    /**
     * 两个整数相加
     */
    private external fun add(a: Int, b: Int): Int

    /**
     * 两个浮点数相乘
     */
    private external fun multiplyDouble(a: Double, b: Double): Double

    /**
     * 计算圆的面积
     */
    private external fun calculateCircleArea(radius: Double): Double

    /**
     * 判断是否为质数
     */
    private external fun isPrime(number: Int): Boolean

    /**
     * 返回问候语
     */
    private external fun hello(name: String): String

    /**
     * 反转字符串
     */
    private external fun reverseString(input: String): String

    /**
     * 字符串转大写
     */
    private external fun toUpperCase(input: String): String

    /**
     * 数组每个元素乘以因子
     */
    private external fun multiplyArray(array: IntArray, factor: Int): IntArray

    /**
     * 计算数组的和
     */
    private external fun sumArray(array: IntArray): Int

    /**
     * 对数组进行排序
     */
    private external fun sortArray(array: IntArray): IntArray

    /**
     * 判断字符是否为元音字母
     */
    private external fun isVowel(c: Char): Boolean

    /**
     * 获取两个数中的最大值
     */
    private external fun maxOfTwo(a: Int, b: Int): Int

    /**
     * 计算阶乘
     */
    private external fun factorial(n: Int): Long

    companion object {
        // 加载 native 库
        init {
            System.loadLibrary("native-lib")
        }
    }
}
