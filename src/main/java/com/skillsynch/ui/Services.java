package com.skillsynch.ui;

import com.skillsynch.service.AdminManageService;
import com.skillsynch.service.AdminService;
import com.skillsynch.service.AdminSkillService;
import com.skillsynch.service.ApplicationService;
import com.skillsynch.service.AuthService;
import com.skillsynch.service.CompanyService;
import com.skillsynch.service.DashboardService;
import com.skillsynch.service.OfferService;
import com.skillsynch.service.OpportunityService;
import com.skillsynch.service.ReportService;
import com.skillsynch.service.ResumeService;
import com.skillsynch.service.StudentService;

/**
 * One shared instance of each service. They are created lazily because creating
 * a service connects to Atlas - that must happen on a background thread, not the UI thread.
 */
public final class Services {

    private static AuthService auth;
    private static StudentService student;
    private static ApplicationService application;
    private static CompanyService company;
    private static OpportunityService opportunity;
    private static AdminService admin;
    private static AdminManageService adminManage;
    private static AdminSkillService adminSkill;
    private static ResumeService resume;
    private static OfferService offer;
    private static DashboardService dashboard;
    private static ReportService report;

    private Services() {
    }

    public static synchronized AuthService auth() {
        if (auth == null) {
            auth = new AuthService();
        }
        return auth;
    }

    public static synchronized StudentService student() {
        if (student == null) {
            student = new StudentService();
        }
        return student;
    }

    public static synchronized ApplicationService application() {
        if (application == null) {
            application = new ApplicationService();
        }
        return application;
    }

    public static synchronized CompanyService company() {
        if (company == null) {
            company = new CompanyService();
        }
        return company;
    }

    public static synchronized OpportunityService opportunity() {
        if (opportunity == null) {
            opportunity = new OpportunityService();
        }
        return opportunity;
    }

    public static synchronized AdminService admin() {
        if (admin == null) {
            admin = new AdminService();
        }
        return admin;
    }

    public static synchronized AdminManageService adminManage() {
        if (adminManage == null) {
            adminManage = new AdminManageService();
        }
        return adminManage;
    }

    public static synchronized AdminSkillService adminSkill() {
        if (adminSkill == null) {
            adminSkill = new AdminSkillService();
        }
        return adminSkill;
    }

    public static synchronized ResumeService resume() {
        if (resume == null) {
            resume = new ResumeService();
        }
        return resume;
    }

    public static synchronized OfferService offer() {
        if (offer == null) {
            offer = new OfferService();
        }
        return offer;
    }

    public static synchronized DashboardService dashboard() {
        if (dashboard == null) {
            dashboard = new DashboardService();
        }
        return dashboard;
    }

    public static synchronized ReportService report() {
        if (report == null) {
            report = new ReportService();
        }
        return report;
    }
}