package com.tva.testlab

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var mainLayout: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var searchButton: Button
    private lateinit var loadingIndicator: ProgressBar
    private lateinit var productListContainer: LinearLayout
    private lateinit var cartBadge: TextView
    private lateinit var promoModal: FrameLayout

    private var cartCount = 0
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Root container
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F8FAFC"))
        }

        mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
        }

        // Header bar
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val appTitle = TextView(this).apply {
            text = "AgentTestLab Shop"
            textSize = 18f
            setTextColor(Color.parseColor("#0F172A"))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        cartBadge = TextView(this).apply {
            id = View.generateViewId()
            text = "Cart: $cartCount"
            textSize = 14f
            setTextColor(Color.WHITE)
            val p = (8 * resources.displayMetrics.density).toInt()
            setPadding(p, p / 2, p, p / 2)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 16f
                setColor(Color.parseColor("#2563EB"))
            }
        }
        header.addView(appTitle)
        header.addView(cartBadge)
        mainLayout.addView(header)

        // Search Bar container
        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (16 * resources.displayMetrics.density).toInt()
                bottomMargin = (12 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        searchInput = EditText(this).apply {
            id = View.generateViewId()
            hint = "Search catalog (e.g. running shoes)"
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.parseColor("#0F172A"))
            textSize = 14f
            val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            layoutParams = lp
            val p = (10 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f
                setStroke(2, Color.parseColor("#CBD5E1"))
                setColor(Color.WHITE)
            }
        }

        searchButton = Button(this).apply {
            id = View.generateViewId()
            text = "Search"
            setTextColor(Color.WHITE)
            textSize = 13f
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = (8 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f
                setColor(Color.parseColor("#2563EB"))
            }
            setOnClickListener {
                triggerSearch(searchInput.text.toString())
            }
        }

        searchRow.addView(searchInput)
        searchRow.addView(searchButton)
        mainLayout.addView(searchRow)

        // Loading indicator (Simulates delayed UI rendering)
        loadingIndicator = ProgressBar(this).apply {
            visibility = View.GONE
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = (24 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }
        mainLayout.addView(loadingIndicator)

        // Product list container
        productListContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        mainLayout.addView(productListContainer)

        root.addView(mainLayout)

        // 3. Intrusive Promotional Banner Modal (Simulates real-world app disruptions)
        promoModal = createPromoModal()
        root.addView(promoModal)

        setContentView(root)
    }

    private fun createPromoModal(): FrameLayout {
        val modalRoot = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#B3000000"))
            visibility = View.VISIBLE // Starts visible to test ScreenNormalizer auto-dismissal!
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val p = (20 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            val lp = FrameLayout.LayoutParams(
                (300 * resources.displayMetrics.density).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.CENTER
            }
            layoutParams = lp
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 24f
                setColor(Color.WHITE)
            }
        }

        val title = TextView(this).apply {
            text = "Special 50% Off Promo!"
            textSize = 18f
            setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Enjoy huge discounts on today's catalog items."
            textSize = 13f
            setTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (8 * resources.displayMetrics.density).toInt()
                bottomMargin = (16 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        val dismissBtn = Button(this).apply {
            id = View.generateViewId()
            text = "Dismiss"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 12f
                setColor(Color.parseColor("#475569"))
            }
            setOnClickListener {
                modalRoot.visibility = View.GONE
            }
        }

        card.addView(title)
        card.addView(sub)
        card.addView(dismissBtn)
        modalRoot.addView(card)

        return modalRoot
    }

    private fun triggerSearch(query: String) {
        productListContainer.removeAllViews()
        loadingIndicator.visibility = View.VISIBLE

        // Simulate 600ms network delay to test UIReadinessLatch
        handler.postDelayed({
            loadingIndicator.visibility = View.GONE
            renderSearchResults(query.ifEmpty { "Running Shoes" })
        }, 600)
    }

    private fun renderSearchResults(query: String) {
        val productRow = LinearLayout(this).apply {
            id = View.generateViewId()
            orientation = LinearLayout.VERTICAL
            val p = (14 * resources.displayMetrics.density).toInt()
            setPadding(p, p, p, p)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f
                setColor(Color.WHITE)
                setStroke(1, Color.parseColor("#E2E8F0"))
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (12 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        val title = TextView(this).apply {
            id = View.generateViewId()
            text = "Premium $query (Black Edition)"
            textSize = 15f
            setTextColor(Color.parseColor("#0F172A"))
        }

        val price = TextView(this).apply {
            text = "$49.99 • In Stock"
            textSize = 13f
            setTextColor(Color.parseColor("#166534"))
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = (4 * resources.displayMetrics.density).toInt()
                bottomMargin = (10 * resources.displayMetrics.density).toInt()
            }
            layoutParams = lp
        }

        val addToCartBtn = Button(this).apply {
            id = View.generateViewId()
            text = "Add to Cart"
            contentDescription = "Add to Cart"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 10f
                setColor(Color.parseColor("#F59E0B")) // Amazon-style amber
            }
            setOnClickListener {
                cartCount++
                cartBadge.text = "Cart: $cartCount (Item Added!)"
                Toast.makeText(this@MainActivity, "Added to cart!", Toast.LENGTH_SHORT).show()
            }
        }

        productRow.addView(title)
        productRow.addView(price)
        productRow.addView(addToCartBtn)
        productListContainer.addView(productRow)
    }
}
