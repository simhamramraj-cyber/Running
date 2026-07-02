package com.roaster.manager;

import com.roaster.BaseController;
import com.roaster.User;

public class ManagerHeroBuilder {

    private ManagerHeroBuilder() {
    }

    public static String build(
            User user,
            OperationsHealth health
    ) {

        return """
        <div class="card"
             style="
                padding:36px;
                position:relative;
                overflow:hidden;">

            <div style="
                display:flex;
                justify-content:space-between;
                align-items:flex-start;
                gap:24px;
                flex-wrap:wrap;">

                <div>

                    <span style="
                        font-size:12px;
                        font-weight:700;
                        color:var(--accent-blue);
                        text-transform:uppercase;
                        letter-spacing:1px;">

                        📡 Operations Center

                    </span>

                    <h1 style="
                        margin:10px 0;
                        font-size:34px;
                        font-weight:800;">

                        Welcome back, %s 👋

                    </h1>

                    <p style="
                        margin:0;
                        font-size:16px;
                        color:var(--text-secondary);">

                        %s

                    </p>

                </div>

                <div style="
                    min-width:240px;
                    background:rgba(37,99,235,.08);
                    border:1px solid rgba(37,99,235,.15);
                    border-radius:16px;
                    padding:20px;">

                    <div style="
                        font-size:12px;
                        color:var(--text-secondary);">

                        Operations Health

                    </div>

                    <div style="
                        margin-top:10px;
                        font-size:34px;
                        font-weight:800;
                        color:#10b981;">

                        %d%%

                    </div>

                    <div style="
                        margin-top:8px;
                        font-size:13px;
                        color:var(--text-secondary);">

                        %s

                    </div>

                </div>

            </div>

        </div>
        """.formatted(

                BaseController.escape(user.getName()),

                BaseController.escape(
                        health.getMessage()
                ),

                health.getScore(),

                BaseController.escape(
                        health.getStatus()
                )

        );

    }

}