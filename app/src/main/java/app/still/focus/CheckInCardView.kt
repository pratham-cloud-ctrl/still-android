package app.still.focus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.time.LocalDate

/** The same native card is used by the opt-in overlay and the permission-free in-app preview. */
class CheckInCardView(
    context: Context,
    private val onComplete: (String) -> Unit,
    private val onContinue: () -> Unit,
    private val onSnooze: () -> Unit,
    private val onDisable: () -> Unit,
) : LinearLayout(context) {
    private val dark = Color.BLACK
    private val white = Color.WHITE
    private val grey = Color.rgb(184, 184, 184)
    private val content = LinearLayout(context).apply { orientation = VERTICAL }
    private val scrollingBody = LinearLayout(context).apply { orientation = VERTICAL }
    private val taskScroll: ScrollView
    private val continueButton: Button
    private val secondaryActions: LinearLayout
    private var actionsInScroll = false
    private var lastTasks: List<Task>? = null
    private var lastRemaining = -1
    private var lastDate: LocalDate? = null
    private var removeBackCallback: (() -> Unit)? = null
    private val registerBackAfterAttach = Runnable {
        if (isAttachedToWindow) registerModernBackCallback()
    }

    init {
        orientation = VERTICAL
        background = GradientDrawable().apply {
            setColor(dark)
            cornerRadii = floatArrayOf(dp(24).toFloat(), dp(24).toFloat(), dp(24).toFloat(), dp(24).toFloat(), 0f, 0f, 0f, 0f)
            setStroke(dp(1), Color.rgb(68, 68, 68))
        }
        clipToOutline = true
        isFocusableInTouchMode = true
        ViewCompat.setAccessibilityPaneTitle(this, "Still unlock check-in")
        setPadding(dp(16), dp(12), dp(16), dp(8))
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            // The window is positioned in usable screen bounds above navigation. Only sideways
            // cutouts need additional content padding; vertical insets would consume the small panel.
            setPadding(dp(16) + safe.left, dp(12), dp(16) + safe.right, dp(8))
            insets
        }
        scrollingBody.addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        taskScroll = ScrollView(context).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = true
            scrollBarStyle = View.SCROLLBARS_INSIDE_OVERLAY
            contentDescription = "Your pending priorities. Scroll to see more."
            addView(scrollingBody, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        addView(taskScroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))
        continueButton = button("Continue to phone", white, dark, onContinue).apply {
            contentDescription = "Continue to phone, dismiss check-in"
        }
        addView(continueButton, continueLayout())
        secondaryActions = LinearLayout(context).apply {
            orientation = HORIZONTAL
            addView(button("Snooze 15 min", dark, grey, onSnooze).apply {
                contentDescription = "Snooze unlock check-ins for 15 minutes"
            }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            addView(button("Turn off", dark, grey, onDisable).apply {
                contentDescription = "Turn off unlock check-ins"
            }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        }
        addView(secondaryActions, secondaryLayout())
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = (MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight).coerceAtLeast(0)
        val childWidth = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        val unrestricted = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        continueButton.measure(childWidth, unrestricted)
        secondaryActions.measure(childWidth, unrestricted)
        val fixedSpace = paddingTop + paddingBottom + continueButton.measuredHeight +
            secondaryActions.measuredHeight + dp(10)
        val limitedHeight = MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED
        val needsScrollableActions = limitedHeight && MeasureSpec.getSize(heightMeasureSpec) < fixedSpace + dp(56)
        if (needsScrollableActions != actionsInScroll) {
            // On a short landscape screen the exact 30% panel cannot hold full-size controls and
            // a task at once. Put everything in the same scroll region rather than clipping Stop.
            (continueButton.parent as? LinearLayout)?.removeView(continueButton)
            (secondaryActions.parent as? LinearLayout)?.removeView(secondaryActions)
            val destination = if (needsScrollableActions) scrollingBody else this
            destination.addView(continueButton, continueLayout())
            destination.addView(secondaryActions, secondaryLayout())
            actionsInScroll = needsScrollableActions
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun continueLayout() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    private fun secondaryLayout() = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2) }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        ViewCompat.requestApplyInsets(this)
        if (Build.VERSION.SDK_INT >= 33 && !registerModernBackCallback()) {
            // Standalone WindowManager roots can finish setting up their dispatcher after attachment.
            post(registerBackAfterAttach)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(registerBackAfterAttach)
        removeBackCallback?.invoke()
        removeBackCallback = null
        super.onDetachedFromWindow()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Handle legacy key dispatch at the root even when a checkbox or button owns focus.
        if (event.keyCode == KeyEvent.KEYCODE_BACK || event.keyCode == KeyEvent.KEYCODE_ESCAPE) {
            if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) onContinue()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun registerModernBackCallback(): Boolean {
        if (Build.VERSION.SDK_INT < 33 || !isAttachedToWindow) return false
        if (removeBackCallback != null) return true
        val dispatcher = findOnBackInvokedDispatcher() ?: return false
        val callback = OnBackInvokedCallback { onContinue() }
        dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback)
        removeBackCallback = { dispatcher.unregisterOnBackInvokedCallback(callback) }
        return true
    }

    fun update(data: AppData) {
        val today = LocalDate.now()
        val pending = focusTasks(data.tasks, today)
        val top = pending.take(3)
        if (top == lastTasks && pending.size == lastRemaining && today == lastDate) return
        lastTasks = top
        lastRemaining = pending.size
        lastDate = today
        content.removeAllViews()
        content.addView(text(if (pending.isEmpty()) "STILL  /  ALL CLEAR" else "STILL  /  ${pending.size} LEFT", 11f, grey, true).apply {
            letterSpacing = .08f
            ViewCompat.setAccessibilityHeading(this, true)
        }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        if (pending.isEmpty()) content.addView(text("Your list is complete.", 17f, white, true),
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) })
        top.forEachIndexed { index, task ->
            val primary = index == 0
            val foreground = if (primary) dark else white
            val card = LinearLayout(context).apply {
                orientation = VERTICAL
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = GradientDrawable().apply {
                    setColor(if (primary) white else Color.rgb(17, 17, 17))
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), if (primary) white else Color.rgb(68, 68, 68))
                }
            }
            val overdue = task.due.isNotBlank() && task.due < today.toString()
            if (overdue) card.addView(text("OVERDUE", 10f, foreground, true).apply { letterSpacing = .06f })
            card.addView(CheckBox(context).apply {
                text = task.title
                setTextColor(foreground)
                textSize = if (index == 0) 18f else 16f
                typeface = Typeface.create(StillFonts.sans, if (index == 0) Typeface.BOLD else Typeface.NORMAL)
                buttonTintList = ColorStateList.valueOf(foreground)
                minHeight = dp(48)
                setPadding(0, dp(4), 0, dp(4))
                setLineSpacing(dp(1).toFloat(), 1f)
                contentDescription = "Complete ${task.title}"
                setOnClickListener {
                    // Persisted repository state owns the visual check; don't leave a failed write looking completed.
                    isChecked = false
                    performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                    onComplete(task.id)
                }
            }, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            content.addView(card, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) })
        }
        if (pending.size > 3) content.addView(text("+ ${pending.size - 3} more in Still", 11f, grey),
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dp(2); bottomMargin = dp(6) })
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = size; setTextColor(color)
        typeface = Typeface.create(StillFonts.sans, if (bold) Typeface.BOLD else Typeface.NORMAL)
        setLineSpacing(dp(2).toFloat(), 1f)
    }

    private fun button(label: String, backgroundColor: Int, foreground: Int, action: () -> Unit) = Button(context).apply {
        text = label; textSize = 13f; isAllCaps = false
        typeface = Typeface.create(StillFonts.sans, Typeface.BOLD)
        setTextColor(foreground); minHeight = dp(48)
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(6), dp(10), dp(6))
        minimumWidth = 0
        includeFontPadding = false
        background = RippleDrawable(ColorStateList.valueOf(Color.argb(35, Color.red(foreground), Color.green(foreground), Color.blue(foreground))), GradientDrawable().apply {
            setColor(backgroundColor); cornerRadius = dp(12).toFloat()
        }, null)
        setOnClickListener { action() }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
}
