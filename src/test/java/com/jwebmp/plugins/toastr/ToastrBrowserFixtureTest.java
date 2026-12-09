package com.jwebmp.plugins.toastr;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.plugins.easingeffects.JQEasingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes the pages the headless-browser specs in {@code src/test/browser} drive in Chrome (run them with
 * {@code node ../../testlib/browser/run.mjs .} after this test).
 */
class ToastrBrowserFixtureTest {

    /** Hostile text for a single quoted JavaScript string inside an inline script block, and for the HTML the toast shows. */
    static final String HOSTILE = "it's \"q\" \\ back</script><script>window.__pwned=1</script><img src=x onerror=\"window.__xss=1\">end";

    private static Page<?> pageWith(ToastrFeature<?>... toasts) {
        Page<?> page = new Page<>();
        DivSimple<?> holder = new DivSimple<>();
        holder.setID("holder");
        for (ToastrFeature<?> toast : toasts) {
            holder.addFeature(toast);
        }
        page.getBody().add(holder);
        return page;
    }

    @Test
    @DisplayName("Four toast types, default options, newest on top")
    void types() {
        ToastrFeature<?> info = new ToastrFeature<>("info message");
        ToastrFeature<?> success = new ToastrFeature<>(ToastrType.Success, "Done", "success message");
        ToastrFeature<?> warning = new ToastrFeature<>(ToastrType.Warning, "Careful", "warning message");
        ToastrFeature<?> error = new ToastrFeature<>(ToastrType.Error, "Broken", "error message");
        for (ToastrFeature<?> f : new ToastrFeature[]{info, success, warning, error}) {
            f.getOptions().setTimeOut(0).setExtendedTimeOut(0);
        }
        BrowserPages.write("toastr-types", pageWith(info, success, warning, error));
    }

    @Test
    @DisplayName("Hostile message and title text with HTML left unescaped (the toastr default)")
    void hostileText() {
        ToastrFeature<?> toast = new ToastrFeature<>(ToastrType.Info, "T:" + HOSTILE, "M:" + HOSTILE);
        toast.getOptions().setTimeOut(0).setExtendedTimeOut(0);
        BrowserPages.write("toastr-hostile", pageWith(toast));
    }

    @Test
    @DisplayName("Hostile message and title text with escapeHtml enabled")
    void hostileTextEscaped() {
        ToastrFeature<?> toast = new ToastrFeature<>(ToastrType.Info, "T:" + HOSTILE, "M:" + HOSTILE);
        toast.getOptions().setTimeOut(0).setExtendedTimeOut(0).setEscapeHtml(true);
        BrowserPages.write("toastr-hostile-escaped", pageWith(toast));
    }

    @Test
    @DisplayName("Position, close button, progress bar and ordering options")
    void options() {
        ToastrFeature<?> first = new ToastrFeature<>(ToastrType.Success, "First", "first message");
        ToastrFeature<?> second = new ToastrFeature<>(ToastrType.Error, "Second", "second message");
        for (ToastrFeature<?> f : new ToastrFeature[]{first, second}) {
            f.getOptions().setPositionClass(ToastrPosition.Toast_Bottom_Left)
                    .setCloseButton(true)
                    .setProgressBar(true)
                    .setNewestOnTop(false)
                    .setTimeOut(60000)
                    .setExtendedTimeOut(60000)
                    .setShowDuration(1234)
                    .setHideDuration(2345)
                    .setShowMethod(JQEasingEffects.fadeIn)
                    .setHideMethod(JQEasingEffects.fadeOut)
                    .setShowEasing(JQEasingEffects.easeOutBounce)
                    .setHideEasing(JQEasingEffects.easeInOutQuad);
        }
        BrowserPages.write("toastr-options", pageWith(first, second));
    }

    @Test
    @DisplayName("Prevent duplicates drops the second identical toast")
    void preventDuplicates() {
        ToastrFeature<?> first = new ToastrFeature<>(ToastrType.Info, "Same", "same message");
        ToastrFeature<?> second = new ToastrFeature<>(ToastrType.Info, "Same", "same message");
        for (ToastrFeature<?> f : new ToastrFeature[]{first, second}) {
            f.getOptions().setPreventDuplicates(true).setTimeOut(0).setExtendedTimeOut(0);
        }
        BrowserPages.write("toastr-duplicates", pageWith(first, second));
    }

    @Test
    @DisplayName("A short time out removes the toast by itself")
    void autoDismiss() {
        ToastrFeature<?> toast = new ToastrFeature<>(ToastrType.Info, "Fleeting", "gone soon");
        toast.getOptions().setTimeOut(200).setHideDuration(50).setShowDuration(10);
        BrowserPages.write("toastr-autodismiss", pageWith(toast));
    }

    @Test
    @DisplayName("A page without a toastr feature shows nothing")
    void none() {
        Page<?> page = new Page<>();
        page.getBody().add(new DivSimple<>().setID("holder"));
        BrowserPages.write("toastr-none", page);
        assertTrue(BrowserPages.globalScripts().stream().anyMatch(s -> s.endsWith("toastr/toastr.js")));
    }
}
