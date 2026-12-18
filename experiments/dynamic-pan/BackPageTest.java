package com.mag.anyauto;

class BackPageTest {
    static final FocusTarget box = new FocusTarget(5, 5, 60, 60);
    static UcarTargets home() {
        UcarTargets page = new UcarTargets();
        for (String id : new String[]{"hc_home_search", "hc_cruise", "hc_go_home", "hc_go_company"})
            page.record(id, box, true, false, false);
        return page;
    }
    public static void main(String[] args) {
        assert !new UcarTargets().rootPage();
        assert home().rootPage();
        for (String id : new String[]{"hc_result_search_list", "hc_result_back_btn", "hc_result_navi_btn",
                "hc_search_go_home_btn", "hc_navi_exit_navi_btn", "hc_navi_exit_navi_bar_positive",
                "car_projection_exit_navi_cancel"}) {
            UcarTargets page = home();
            page.record(id, box, true, false, false);
            assert !page.rootPage() : id;
        }
        System.out.println("Back page tests passed");
    }
}
