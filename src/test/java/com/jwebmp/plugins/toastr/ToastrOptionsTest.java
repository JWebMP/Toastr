/*
 * Copyright (C) 2017 GedMarc
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.jwebmp.plugins.toastr;

import com.jwebmp.plugins.easingeffects.JQEasingEffects;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * @author GedMarc
 */
public class ToastrOptionsTest {

    public ToastrOptionsTest() {}

    /**
     * The expected options block. Property names are serialised in alphabetical order, and every emitted statement is
     * terminated by a new line.
     */
    private static String expectedOptions(boolean debug, String showMethod) {
        return "toastr.options = {\n" + "  \"closeButton\" : false,\n"
                + "  \"debug\" : " + debug + ",\n"
                + "  \"escapeHtml\" : false,\n"
                + "  \"extendedTimeOut\" : \"1000\",\n"
                + "  \"hideDuration\" : \"1000\",\n"
                + "  \"hideEasing\" : \"linear\",\n"
                + "  \"hideMethod\" : \"fadeOut\",\n"
                + "  \"newestOnTop\" : true,\n"
                + "  \"positionClass\" : \"toast-top-right\",\n"
                + "  \"preventDuplicates\" : false,\n"
                + "  \"progressBar\" : false,\n"
                + "  \"showDuration\" : \"300\",\n"
                + "  \"showEasing\" : \"swing\",\n"
                + "  \"showMethod\" : \"" + showMethod + "\",\n"
                + "  \"timeOut\" : \"5000\"\n"
                + "};\n";
    }

    @Test
    public void testSomeMethod() {
        ToastrOptions to = new ToastrOptions();
        System.out.println(to.toString());
    }

    @Test
    public void testSomeMethod2() {
        // ToastrFeature to = new ToastrFeature(ToastrType.Info, "message", null);
        ToastrFeature to = new ToastrFeature("Message");
        to.getOptions().setDebug(true);
        to.getOptions().setShowMethod(JQEasingEffects.fadeIn);
        System.out.println(to.renderJavascript());

        Assertions.assertEquals(
                expectedOptions(true, "fadeIn") + "toastr['info']('Message');\n",
                to.renderJavascript().toString());
    }

    @Test
    public void testTitleMessage() {
        // ToastrFeature to = new ToastrFeature(ToastrType.Info, "message", null);
        ToastrFeature to = new ToastrFeature(ToastrType.Error, "Title Test", "Message");
        to.getOptions().setDebug(true);
        to.getOptions().setShowMethod(JQEasingEffects.easeOutSine);
        System.out.println(to.renderJavascript());

        Assertions.assertEquals(
                expectedOptions(true, "easeOutSine") + "toastr['error']('Message','Title Test');\n",
                to.renderJavascript().toString());
    }

    @Test
    public void testSomeMethod3() {
        ToastrFeature to = new ToastrFeature();
        System.out.println(to.renderJavascript());

        Assertions.assertEquals(
                expectedOptions(false, "fadeIn") + "toastr['info']('');\n",
                to.renderJavascript().toString());
    }
}
