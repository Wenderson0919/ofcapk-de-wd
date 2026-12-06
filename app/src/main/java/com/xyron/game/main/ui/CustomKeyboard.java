package com.xyron.game.main.ui;

import android.app.Activity;
import android.content.Context;
import android.text.Editable;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.constraintlayout.widget.ConstraintLayout;

import com.xyron.game.R;

import java.util.ArrayList;

public class CustomKeyboard {
    private static final int BASE_TOP_MARGIN_DP = 24;

    public interface InputListener {
        void OnInputEnd(String str);
    }

    private LinearLayout mInputLayout = null;
    private EditText mInputEt = null;

    private Button mButtonSlash = null;
    private Button mButtonHistoryNext = null;
    private Button mButtonHistoryPrev = null;
    private Button mButtonSend = null;

    private final Activity mContext;
    private boolean mIsShowing = false;
    private String mSavedInput = null;
    private final int mMaxHistory = 20;
    private final ArrayList<String> mInputHistory;
    private int mCurrentHistoryMessage = 0;
    private int mLastKeyboardHeight = 0;
    private final int mBaseTopMarginPx;

    public boolean IsShowing() {
        return mIsShowing;
    }

    public CustomKeyboard(Activity act) {
        mContext = act;
        mBaseTopMarginPx = Math.round(
                act.getResources().getDisplayMetrics().density * BASE_TOP_MARGIN_DP
        );

        ConstraintLayout layout = (ConstraintLayout) act.getLayoutInflater().inflate(R.layout.layout_keyboard, null);
        mContext.addContentView(layout, new ConstraintLayout.LayoutParams(-1, -1));

        mInputLayout = layout.findViewById(R.id.main_input);
        mInputEt = layout.findViewById(R.id.main_et_input);
        mButtonSlash = layout.findViewById(R.id.main_but_input_slash);
        mButtonHistoryPrev = layout.findViewById(R.id.main_but_input_prev);
        mButtonHistoryNext = layout.findViewById(R.id.main_but_input_next);
        mButtonSend = layout.findViewById(R.id.main_but_input_send);
        mInputHistory = new ArrayList<>();

        mButtonSlash.setOnClickListener(view ->
                mInputEt.getText().insert(mInputEt.getSelectionStart(), "/")
        );

        mButtonHistoryPrev.setOnClickListener(view -> {
            mCurrentHistoryMessage--;
            if (mCurrentHistoryMessage < 0) {
                mCurrentHistoryMessage = 0;
            }
            if (mCurrentHistoryMessage <= 0) {
                mInputEt.setText("");
                return;
            }

            mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
            mInputEt.setSelection(mInputEt.getText().length());
        });

        mButtonHistoryNext.setOnClickListener(view -> {
            mCurrentHistoryMessage++;
            if ((mCurrentHistoryMessage - 1) >= mInputHistory.size()) {
                mCurrentHistoryMessage--;
            }
            if (mCurrentHistoryMessage <= 0) {
                return;
            }

            mInputEt.setText(mInputHistory.get(mCurrentHistoryMessage - 1));
            mInputEt.setSelection(mInputEt.getText().length());
        });

        mButtonSend.setOnClickListener(view -> submitInput());

        mInputEt.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView textView, int actionId, KeyEvent keyEvent) {
                if (actionId == EditorInfo.IME_ACTION_DONE
                        || actionId == EditorInfo.IME_ACTION_NEXT
                        || actionId == EditorInfo.IME_ACTION_SEND
                        || (keyEvent != null
                        && keyEvent.getAction() == KeyEvent.ACTION_DOWN
                        && keyEvent.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                    submitInput();
                    return true;
                }
                return false;
            }
        });

        HideInputLayout();
    }

    public void onHeightChanged(int height) {
        mLastKeyboardHeight = Math.max(height, 0);
        applyTopPosition();
    }

    public void ShowInputLayout() {
        if (mIsShowing) {
            return;
        }

        mIsShowing = true;
        mCurrentHistoryMessage = 0;

        if (mSavedInput != null) {
            mInputEt.setText(mSavedInput);
            mInputEt.setSelection(mInputEt.getText().length());
        }

        applyTopPosition();
        mInputLayout.setVisibility(View.VISIBLE);
        mInputLayout.bringToFront();

        mInputEt.postDelayed(() -> {
            mInputEt.requestFocus();
            mInputEt.setSelection(mInputEt.getText() != null ? mInputEt.getText().length() : 0);
            InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.showSoftInput(mInputEt, InputMethodManager.SHOW_IMPLICIT);
            }
        }, 60);
    }

    public void HideInputLayout() {
        mCurrentHistoryMessage = 0;

        if (mInputEt != null && mInputEt.getEditableText() != null) {
            mSavedInput = mInputEt.getEditableText().toString();
        }

        View currentFocus = mContext.getCurrentFocus();
        if (currentFocus != null) {
            InputMethodManager imm = (InputMethodManager) mContext.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(currentFocus.getWindowToken(), 0);
            }
        }

        applyTopPosition();
        if (mInputLayout != null) {
            mInputLayout.setVisibility(View.GONE);
        }
        mIsShowing = false;
    }

    private void applyTopPosition() {
        if (mInputLayout == null) {
            return;
        }

        ViewGroup.LayoutParams rawParams = mInputLayout.getLayoutParams();
        if (rawParams instanceof ConstraintLayout.LayoutParams) {
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) rawParams;
            params.topToTop = ConstraintLayout.LayoutParams.PARENT_ID;
            params.bottomToBottom = ConstraintLayout.LayoutParams.UNSET;
            params.topMargin = mBaseTopMarginPx;
            params.bottomMargin = 0;
            mInputLayout.setLayoutParams(params);
        } else if (rawParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) rawParams;
            params.topMargin = mBaseTopMarginPx;
            params.bottomMargin = 0;
            mInputLayout.setLayoutParams(params);
        }
    }

    private void submitInput() {
        Editable editableText = mInputEt.getText();
        if (editableText == null) {
            return;
        }

        String str = editableText.toString();
        mInputEt.setText("");
        OnInputEnd(str);
    }

    private void OnInputEnd(String str) {
        if (mInputHistory.size() >= mMaxHistory) {
            mInputHistory.remove(mInputHistory.size() - 1);
        }
        mInputHistory.add(0, str);

        InputListener listener = (InputListener) mContext;
        listener.OnInputEnd(str);
    }
}
