package com.yjorimhdok.pephan.i18n

/**
 * Port 1:1 từ: artifacts/pephan/src/i18n/translation-sections.ts
 */
data class TranslationSection(
    val title: String,
    val keys: List<String>,
)

val TRANSLATION_SECTIONS: List<TranslationSection> = listOf(
    TranslationSection("Điều hướng", listOf("nav_today", "nav_history", "nav_totals", "nav_advances", "nav_settings")),
    TranslationSection(
        "Ô chọn (Header)",
        listOf(
            "worker_label", "worker_label_lc", "worker_label_khoan", "garden_label", "garden_label_lc",
            "not_selected", "lc_worker_fallback", "lc_owner_fallback", "no_data_totals", "n_workers_unit",
            "n_workers_other", "pick_worker", "pick_worker_lc", "pick_worker_khoan", "pick_garden",
            "pick_garden_lc", "no_workers", "no_workers_lc", "no_workers_khoan", "no_gardens",
            "no_gardens_lc", "add_in_settings", "toast_selected", "toast_worker_selected",
            "toast_worker_selected_lc", "toast_garden_selected", "toast_garden_selected_lc",
            "toast_signed_out", "toast_dark_on", "toast_light_on", "toast_mode_khoan", "toast_mode_ngay",
            "toast_day_saved", "toast_day_removed",
        ),
    ),
    TranslationSection(
        "Menu & Hồ sơ",
        listOf(
            "menu_sign_out", "menu_sign_in", "menu_settings", "menu_about", "menu_dark", "menu_light",
            "menu_guest", "nav_menu", "menu_profile", "menu_notifications", "menu_help", "menu_app_settings",
            "menu_about_app", "menu_theme_label", "menu_greeting", "menu_greeting_sub", "avatar_pick_photo",
            "avatar_saved", "avatar_invalid_file", "avatar_save_error", "profile_name_ph", "profile_name_save",
        ),
    ),
    TranslationSection(
        "Loại công việc",
        listOf(
            "job_lam_cong", "job_hai_ca_phe", "job_hai_tieu", "add_custom_job_btn", "custom_job_name_ph",
            "custom_job_section", "del_job_title", "del_job_msg", "del_job_confirm", "del_job_cancel",
        ),
    ),
    TranslationSection(
        "Kiểu tính khoán",
        listOf(
            "calc_type_dialog_title", "calc_type_ho", "calc_type_ho_desc", "calc_type_sao",
            "calc_type_sao_desc", "calc_type_kg", "calc_type_kg_desc", "calc_type_bao",
            "calc_type_bao_desc", "calc_type_sl_kg", "calc_type_sl_kg_desc", "calc_type_required",
            "calc_type_choose_btn", "change_calc_type_btn", "calc_type_label_ho", "calc_type_label_sao",
            "calc_type_label_kg", "calc_type_label_bao", "calc_type_label_sl_kg", "ho_count_label",
            "ho_price_label", "bao_count_label", "bao_price_label", "bao_unit", "bag_preset_group_label",
            "sl_kg_count_label", "sl_kg_price_label", "total_bag_label", "total_sl_kg_label",
            "area_for_reference", "monthly_breakdown_toggle", "monthly_breakdown_hide",
            "monthly_breakdown_date_col", "monthly_breakdown_income_col", "monthly_breakdown_total",
            "sao_area_label", "sao_price_label", "unit_met", "unit_sao", "unit_hecta",
            "sao_workers_label", "khoan_save_btn", "ho_unit", "sao_unit", "today_khoan_total",
            "today_khoan_income",
        ),
    ),
    TranslationSection(
        "Hôm nay – Hái khoán",
        listOf(
            "price_dialog_title", "price_hint", "job_dialog_title", "price_placeholder", "price_unit",
            "kg_total_label", "kg_total_label_khoan", "erase_nums", "erase_nums_body", "col_label",
            "add_col", "delete_col", "delete_col_body", "add_custom_price", "custom_price_btn",
            "custom_hours_btn", "action_add", "custom_price_placeholder", "custom_salary_placeholder",
            "custom_rate_placeholder", "custom_hours_placeholder", "hour_label", "daily_total",
            "calc_income", "today_income", "divide_label", "save_data", "update_data", "auto_saving",
            "auto_saved", "auto_save_hint",
        ),
    ),
    TranslationSection(
        "Thông báo kiểm tra / lỗi",
        listOf(
            "val_loading", "val_need_worker_hai", "val_need_worker_khoan", "val_need_garden",
            "val_need_price", "val_need_worker_lc", "val_need_garden_lc", "warn_need_worker_hai",
            "warn_need_worker_khoan", "warn_need_garden", "warn_need_worker_lc", "warn_need_garden_lc",
        ),
    ),
    TranslationSection(
        "Hôm nay – Làm công",
        listOf(
            "lc_label", "salary_label", "overtime_label", "ot_abbr", "ot_hour_unit", "month_word",
            "reset_month", "already_marked", "not_marked", "overtime_btn", "overtime_total_label",
            "day_num", "ot_hours_label", "ot_rate_label", "confirm_btn", "confirm_today", "confirm_day",
            "worked_stat", "absent_stat", "ot_stat", "calc_month_income", "month_income", "legend_worked",
            "legend_half", "legend_custom_h", "legend_absent", "legend_today", "legend_paid_full",
            "legend_paid_partial", "legend_hint", "ot_blocked_custom", "ot_hour_unit_plural",
            "custom_hours_title", "admin_salary_label", "selected_label", "admin_salary_saved",
            "admin_salary_need_sel", "no_overtime", "day_total", "reset_confirm_title",
            "reset_confirm_body", "reset_btn", "cancel_btn", "save_salary_btn",
        ),
    ),
    TranslationSection(
        "Đợt làm việc",
        listOf(
            "end_period_menu", "end_period_confirm_title", "end_period_confirm_body", "end_period_btn",
            "end_period_no_data", "period_label", "current_period_label", "this_period_label",
            "period_history_section", "period_days_count",
        ),
    ),
    TranslationSection(
        "Chế độ hái (khoán / ngày)",
        listOf(
            "hai_mode_khoan", "hai_mode_ngay", "badge_hai_ngay", "badge_hai_khoan", "total_hai_khoan",
            "total_hai_ngay", "badge_lam_khoan", "badge_lam_ngay",
        ),
    ),
    TranslationSection(
        "Lịch sử",
        listOf(
            "history_title_hai", "history_title_khoan", "history_title_lc", "no_data", "no_worker_title",
            "no_worker_title_khoan", "no_worker_body", "no_worker_body_khoan", "edit_btn", "update_btn",
            "delete_btn", "confirm_delete", "garden_owner_label", "employer_label",
            "attendance_start_hint", "status_worked", "status_absent",
        ),
    ),
    TranslationSection(
        "Tính tổng & Phiếu in",
        listOf(
            "totals_title", "worked_days_label", "days_unit", "absent_days", "ot_hours_short",
            "total_income", "deducted_label", "print_btn", "deduct_btn", "no_advances", "advances_count",
            "pick_deduct_title", "pick_deduct_hint", "no_advance_items", "select_all", "deselect_all",
            "total_deduct", "confirm_deduct", "deduct_day_btn", "pick_day_deduct_title",
            "pick_day_deduct_hint", "no_day_deduct_items", "day_detail", "status_worked_short",
            "status_absent_short", "admin_salary_row", "no_ot_row", "varied_hours", "summary_title",
            "month_summary_worked", "month_summary_absent", "month_summary_income", "export_report_btn",
            "copy_success", "total_area_label", "total_hole_label", "total_bag_label_hist",
            "total_sl_kg_label_hist", "report_month_label", "report_worker_label", "report_owner_label",
            "report_job_label", "report_day_off", "worker_picker", "owner_picker", "print_days_label",
            "print_days_label_hai", "print_ot_label", "print_salary_label", "print_ot_pay_label",
            "print_total_label", "print_slip_btn", "deduct_row_label", "print_receipt_lc_title",
            "print_receipt_lc_sub", "print_thu_col", "print_status_col", "print_salary_col",
            "print_income_col", "print_net_label", "print_date_label", "print_deduct_row",
            "print_unit_day", "print_unit_hour", "kg_total_label_short", "total_kg_label",
            "total_income_label", "per_person_label", "records_count", "records_count_khoan",
            "no_records_found", "tap_to_reveal", "col_detail", "day_income_label",
        ),
    ),
    TranslationSection(
        "Thiết lập (Settings)",
        listOf(
            "settings_title", "job_type_section", "in_use_badge", "change_job", "manage_workers",
            "manage_workers_lc", "manage_gardens", "manage_gardens_lc", "worker_placeholder",
            "worker_placeholder_lc", "garden_placeholder", "garden_placeholder_lc", "no_workers_yet",
            "no_gardens_yet", "confirm_del_worker", "confirm_del_garden", "del_worker_title",
            "del_garden_title",
        ),
    ),
    TranslationSection(
        "Cài đặt ứng dụng",
        listOf(
            "app_settings_title", "appearance", "light_mode", "dark_mode", "theme_switch_title",
            "theme_switch_desc", "theme_color_ios", "theme_color_coloros", "theme_color_harmonyos",
            "theme_color_oneui", "theme_color_hyperos", "theme_color_funtouch", "display_mode_title",
            "display_mode_desc", "light_mode_desc", "dark_mode_desc", "in_use", "ui_theme_section",
            "ui_theme_desc", "language_section", "lang_section_title", "lang_section_sub",
            "lang_vi_label", "lang_vi_sub", "lang_ede_label", "lang_ede_sub", "lang_note", "welcome",
            "app_tagline", "backup_title", "backup_desc", "export_title", "export_sub", "import_title",
            "import_sub", "import_warn", "import_success", "account_section", "guest_mode",
            "guest_limited", "sync_pephan", "sync_desc", "sign_in_google", "sign_out_btn", "sync_data",
            "sync_local_note", "user_default", "under_dev", "feature_dev_title", "ede_coming",
            "understood",
        ),
    ),
    TranslationSection(
        "Chọn công việc",
        listOf(
            "job_sel_title", "job_sel_sub", "hai_khoan", "hai_khoan_sub", "lam_cong_sub", "other_job",
            "job_name_placeholder", "go_back", "pick_hai_type", "ca_phe_price", "tieu_price",
            "change_in_settings",
        ),
    ),
    TranslationSection(
        "Chọn ngôn ngữ",
        listOf("lang_sel_title", "lang_sel_sub", "lang_can_change", "coming_soon", "vi_label", "vi_sub", "ede_label", "ede_sub"),
    ),
    TranslationSection(
        "Ứng tiền",
        listOf(
            "advances_title", "adv_page_title", "adv_print_btn", "adv_owner_label", "adv_selection_hint",
            "adv_total_label", "adv_items_count", "adv_add_title", "adv_name_placeholder",
            "adv_qty_placeholder", "adv_price_placeholder", "adv_err_name", "adv_err_price",
            "adv_add_btn", "adv_list_title", "adv_empty_title", "adv_empty_sub", "adv_edit_title",
            "adv_edit_name_ph", "adv_err_edit_name", "adv_err_edit_price", "adv_save_btn",
            "adv_pick_worker", "adv_pick_owner", "adv_shared_who", "adv_people", "adv_shared_badge",
            "adv_shared_title", "adv_per_person", "adv_shared_hint", "adv_mark_paid_btn",
            "adv_paid_badge", "adv_undo_paid_btn", "adv_paid_confirm_title", "adv_paid_confirm_body",
            "adv_paid_confirm_ok", "adv_unpaid_confirm_title", "adv_unpaid_confirm_body",
            "adv_unpaid_confirm_ok", "adv_paid_count_label",
        ),
    ),
    TranslationSection(
        "Màn hình đăng nhập",
        listOf("login_sub", "login_google_title", "login_google_sub", "login_or", "login_guest_title", "login_guest_sub"),
    ),
    TranslationSection(
        "Nhãn số người làm",
        listOf(
            "worker_count_pair", "worker_count_family", "worker_count_group", "worker_unit_person",
            "update_workers_btn", "select_hours_label", "worker_name_ph", "worker_slots_popup_title",
            "slots_total",
        ),
    ),
    TranslationSection(
        "Thống kê (Hái khoán)",
        listOf(
            "stats_btn", "stats_title", "stats_title_khoan", "stats_select_all", "stats_total_kg",
            "stats_total_income", "stats_no_data", "stats_loading", "stats_deselect",
            "stat_worker_unit", "stat_garden_unit", "currency_mil", "currency_k",
        ),
    ),
    TranslationSection("Đồng bộ mạng", listOf("sync_banner_msg")),
    TranslationSection("Đếm ứng tiền ở Tính tổng", listOf("adv_count_found")),
    TranslationSection(
        "Trang giới thiệu",
        listOf(
            "about_tagline", "about_version", "about_intro_title", "about_intro_body",
            "about_features_title", "about_feat_1", "about_feat_2", "about_feat_3", "about_feat_4",
            "about_feat_5", "about_author_title", "about_author_role",
        ),
    ),
    TranslationSection(
        "Tìm kiếm",
        listOf(
            "search_hint_title", "search_hint_date", "search_hint_date_ex", "search_hint_worker",
            "search_hint_worker_ex", "search_recent", "search_no_data", "search_no_result",
            "search_found", "search_count", "search_for", "search_more", "search_and", "search_view",
            "search_placeholder", "search_ph_hai", "search_ph_lc", "search_bar_hint",
        ),
    ),
    TranslationSection(
        "Thứ trong tuần",
        listOf(
            "day_mon", "day_tue", "day_wed", "day_thu", "day_fri", "day_sat", "day_sun",
            "day_mon_s", "day_tue_s", "day_wed_s", "day_thu_s", "day_fri_s", "day_sat_s", "day_sun_s",
            "day_col",
        ),
    ),
    TranslationSection(
        "Mật mã xoá (PIN)",
        listOf(
            "pin_section", "pin_section_desc", "pin_not_set", "pin_setup_btn", "pin_change_btn",
            "pin_remove_btn", "pin_verify_title", "pin_verify_sub", "pin_create_title",
            "pin_create_step1", "pin_create_step2", "pin_change_step1", "pin_wrong", "pin_mismatch",
            "pin_set_ok", "pin_changed_ok", "pin_removed_ok",
        ),
    ),
    TranslationSection(
        "Công việc phụ",
        listOf(
            "secondary_job_btn", "secondary_job_title", "secondary_job_add", "secondary_job_edit",
            "secondary_job_select_type", "secondary_job_total", "secondary_job_save",
            "secondary_job_clear", "secondary_job_label", "secondary_job_income_label",
            "secondary_job_name_label", "secondary_job_name_ph",
        ),
    ),
    TranslationSection(
        "Hộp thoại số tiền đã lấy",
        listOf(
            "custom_amount_dialog_title", "custom_amount_day_total", "custom_amount_taken_label",
            "custom_amount_remaining", "custom_amount_remaining_label", "custom_amount_placeholder",
            "full_day_income", "custom_amount_unit_hint", "custom_amount_clear", "action_save",
        ),
    ),
    TranslationSection(
        "Nhãn tóm tắt ngày đã trừ",
        listOf("deducted_days_header", "deducted_amount_header", "deducted_and", "deducted_remaining", "deducted_original"),
    ),
    TranslationSection(
        "Bảng xếp hạng (Hạng)",
        listOf(
            "ranking_btn", "ranking_title", "ranking_job_ca_phe", "ranking_job_tieu",
            "ranking_job_lam_cong", "ranking_job_lam_khoan", "ranking_no_data", "ranking_no_price",
            "ranking_income_label", "ranking_pick_owner", "ranking_all_owners", "ranking_days_unit",
            "ranking_filter_all", "ranking_filter_pick_date", "ranking_filter_view_date",
            "team_ranking_title", "team_ranking_empty", "ranking_leader_label",
        ),
    ),
    TranslationSection(
        "Đối chiếu, Đọc số & QR",
        listOf(
            "reconcile_btn", "reconcile_title", "reconcile_mode_kg", "reconcile_mode_cols",
            "reconcile_no_data", "reconcile_col", "reconcile_total", "reconcile_pick_owner",
            "reconcile_pick_worker", "reconcile_pick_hint", "read_nums_btn", "read_nums_on_hint",
            "read_day_btn", "read_stop_btn", "read_col_word", "read_equals_word", "read_total_word",
            "read_unsupported", "audio_settings_title", "audio_speed_label", "audio_speed_slow",
            "audio_speed_normal", "audio_speed_fast", "audio_speed_very_fast", "audio_test_btn",
            "audio_test_phrase", "reconcile_qr_scan_btn", "reconcile_qr_code_btn",
            "reconcile_qr_code_title", "reconcile_qr_scan_title", "reconcile_qr_workers_title",
            "reconcile_qr_back", "reconcile_qr_all_owners", "reconcile_qr_all_workers",
            "reconcile_qr_workers_unit", "reconcile_qr_days_unit", "reconcile_qr_scan_hint",
            "reconcile_qr_dense_hint", "reconcile_qr_too_large_title", "reconcile_qr_too_large_desc",
            "reconcile_qr_switch_compact", "reconcile_qr_copy_btn", "reconcile_qr_copied",
            "reconcile_qr_copy_fail", "reconcile_qr_save_btn", "reconcile_qr_opening_cam",
            "reconcile_qr_camera_unavailable", "reconcile_qr_camera_denied",
            "reconcile_qr_fallback_hint", "reconcile_qr_point_hint", "reconcile_qr_pick_image",
            "reconcile_qr_paste_btn", "reconcile_qr_paste_placeholder", "reconcile_qr_decode_btn",
            "reconcile_qr_invalid", "reconcile_qr_not_found_img", "reconcile_qr_compare_owner",
            "reconcile_qr_tap_worker_hint", "reconcile_qr_unpaired_badge", "reconcile_qr_match",
            "reconcile_qr_mismatch", "reconcile_qr_match_short", "reconcile_qr_mismatch_short",
            "reconcile_qr_mismatch_cells", "reconcile_qr_verdict_match", "sync_qr_title",
            "sync_qr_khoan_only_hint", "sync_qr_tab_scan", "sync_qr_tab_generate", "sync_qr_tab_doc",
            "sync_qr_scan_desc", "sync_qr_cam_fallback_hint", "sync_qr_err_invalid",
            "sync_qr_err_reconcile_code", "sync_qr_err_not_khoan", "sync_qr_imported_toast",
            "sync_qr_updated_toast", "sync_qr_already_up_to_date", "sync_qr_has_conflicts",
            "sync_qr_stat_added", "sync_qr_stat_synced", "sync_qr_stat_diff", "sync_qr_conflict_note",
            "sync_qr_overwrite_btn", "sync_qr_scan_another", "sync_qr_done_btn",
            "sync_qr_import_now_btn", "sync_qr_date_section", "sync_qr_all_dates",
            "sync_qr_generate_btn", "sync_qr_pick_both_err", "sync_qr_no_data_for_selection",
            "sync_qr_pick_fewer_dates", "sync_qr_dense_hint", "sync_qr_show_hint", "sync_qr_doc_desc",
            "sync_qr_doc_upload_hint", "sync_qr_doc_capture_btn", "sync_qr_doc_pick_photo",
            "sync_qr_doc_scanning", "sync_qr_doc_ocr_failed", "sync_qr_doc_rescan",
            "sync_qr_doc_worker_ph", "sync_qr_doc_date_label", "sync_qr_doc_grid_title",
            "sync_qr_doc_add_col", "sync_qr_doc_raw_text", "sync_qr_doc_confirm_btn",
            "sync_qr_doc_no_nums", "sync_qr_doc_pick_worker", "sync_qr_doc_saved",
            "api_setup_btn", "api_setup_title", "api_setup_subtitle",
            "api_setup_required", "api_setup_key_label", "api_setup_key_ph",
            "api_setup_hint", "api_setup_saved", "api_setup_deleted",
            "api_setup_empty_err", "api_setup_configured", "api_setup_missing",
            "api_setup_paste", "api_setup_delete", "api_setup_save",
            "api_setup_pasted", "api_setup_clipboard_empty",
            "reconcile_qr_verdict_mismatch", "reconcile_qr_local_worker_label",
            "reconcile_qr_not_paired", "reconcile_qr_pick_local_hint", "reconcile_qr_compact_note",
            "reconcile_qr_filter_all", "reconcile_qr_only_local", "reconcile_qr_only_remote",
            "reconcile_qr_this_device", "reconcile_qr_other_device", "reconcile_qr_result_label",
        ),
    ),
    TranslationSection(
        "Kết hợp công việc",
        listOf(
            "combine_section", "combine_section_desc", "combine_enabled", "combine_disabled",
            "combine_pin_hint", "combine_jobs_label", "combine_today_title", "combine_no_data",
            "combine_has_data", "combine_switch",
        ),
    ),
    TranslationSection(
        "Chọn chế độ hố",
        listOf("no_gardens_ho", "ho_worker_double_tap_hint", "no_workers_ho", "ho_split_hint", "currency_nghin"),
    ),
    TranslationSection(
        "Chi tiết sào / hố",
        listOf(
            "doi_lam_label", "doi_label", "tong_label", "don_gia_label", "so_nguoi_label",
            "gia_ho_label", "total_ho_short", "total_sao_short", "tong_cong_label",
        ),
    ),
    TranslationSection(
        "Làm chung",
        listOf("lam_chung_label", "lam_chung_hint", "lam_chung_badge", "lam_chung_on", "lam_chung_off"),
    ),
    TranslationSection(
        "Hợp tác hái",
        listOf(
            "coop_harvest_label", "coop_badge", "coop_with_label", "coop_need_workers",
            "coop_need_record", "coop_clear_btn", "coop_save_btn", "coop_gross_label",
        ),
    ),
    TranslationSection(
        "Sao lưu & Khôi phục",
        listOf(
            "backup_section_title", "backup_section_sub", "export_btn_title", "export_btn_sub",
            "import_btn_title", "import_btn_sub",
        ),
    ),
    TranslationSection("Bật/tắt làm nhóm / gia đình", listOf("group_work_toggle")),
    TranslationSection(
        "Cảnh báo trùng ngày",
        listOf("dup_warn_title", "dup_warn_body_mid", "dup_warn_body_q", "dup_warn_confirm"),
    ),
    TranslationSection(
        "Bước thêm người (Khởi tạo)",
        listOf(
            "people_title", "people_sub", "people_worker_label", "people_worker_placeholder",
            "people_add_worker_aria", "people_owner_label", "people_owner_placeholder",
            "people_add_owner_aria", "people_continue", "people_skip",
        ),
    ),
    TranslationSection(
        "Bước đặt tên (Khởi tạo)",
        listOf("nickname_title", "nickname_sub", "nickname_placeholder", "nickname_confirm", "nickname_skip"),
    ),
    TranslationSection("Nhãn gợi ý giao diện", listOf("hint_switch_job", "hint_switch_mode", "hint_reset")),
    TranslationSection(
        "Trung tâm thông báo",
        listOf(
            "notif_title", "notif_clear_all", "notif_empty", "notif_section_reminders",
            "notif_section_activity", "notif_no_worker_empty", "notif_no_worker_pick",
            "notif_no_record_today", "notif_add_now", "notif_setup", "notif_no_garden_empty",
            "notif_no_garden_pick", "notif_no_job", "notif_worker_fallback", "notif_no_price_hai_pre",
            "notif_no_price_hai_suf", "notif_enter_price", "notif_no_price_khoan",
            "notif_default_salary", "notif_check", "bubble_pending_pre", "bubble_pending_suf",
            "bubble_events_pre", "bubble_events_suf", "bubble_tap",
        ),
    ),
    TranslationSection(
        "Hướng dẫn nhanh (Tour)",
        listOf(
            "tour_skip", "tour_next", "tour_done", "tour_step_search_title", "tour_step_search_desc",
            "tour_step_worker_title", "tour_step_worker_desc", "tour_step_garden_title",
            "tour_step_garden_desc", "tour_step_totals_title", "tour_step_totals_desc",
        ),
    ),
    TranslationSection(
        "Màn hình giới thiệu",
        listOf(
            "intro_overview_label", "intro_skip", "intro_next", "intro_start",
            "intro_slide1_title", "intro_slide1_sub", "intro_slide1_b1", "intro_slide1_b2",
            "intro_slide1_b3", "intro_slide2_title", "intro_slide2_sub", "intro_slide2_b1",
            "intro_slide2_b2", "intro_slide2_b3", "intro_slide3_title", "intro_slide3_sub",
            "intro_slide3_b1", "intro_slide3_b2", "intro_slide3_b3",
        ),
    ),
)
