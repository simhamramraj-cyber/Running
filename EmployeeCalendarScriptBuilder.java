package com.roaster;

public class EmployeeCalendarScriptBuilder {

    private EmployeeCalendarScriptBuilder() {
    }

    public static String build(User user) {

        return """
<script src="https://cdn.jsdelivr.net/npm/fullcalendar@6.1.8/index.global.min.js"></script>

<script>

const userRole="%s";

let calendar;

let currentView="dayGridMonth";

let currentDate=new Date();

function closeEventModal(){

    document.getElementById("eventModal").style.display="none";
    document.getElementById("eventModalOverlay").style.display="none";

}

function openEventModal(info){

    document.getElementById("modalTaskName").textContent =
        info.event.title;

    document.getElementById("modalPriority").textContent =
        info.event.extendedProps.priority;

    document.getElementById("modalStart").textContent =
        info.event.start.toLocaleString();

    document.getElementById("modalEnd").textContent =
        info.event.end
            ? info.event.end.toLocaleString()
            : "-";

    document.getElementById("eventModalOverlay").style.display="block";
    document.getElementById("eventModal").style.display="block";

}

function loadCalendar(timezone){

    if(calendar){

        currentView = calendar.view.type;
        currentDate = calendar.getDate();

        calendar.destroy();

    }

    calendar = new FullCalendar.Calendar(

        document.getElementById("calendar"),

        {

            initialView:currentView,

            initialDate:currentDate,

            firstDay:1,

            height:800,

            timeZone:timezone,

            nowIndicator:true,

            selectable:false,

            dayMaxEvents:true,

            stickyHeaderDates:true,

            headerToolbar:{

                left:"prev,next today",

                center:"title",

                right:"dayGridMonth,timeGridWeek,timeGridDay"

            },

            events: function(fetchInfo, successCallback, failureCallback){
                
                const url =
                    "/calendar-data"
                    + "?timezone=" + encodeURIComponent(timezone)
                    + "&start=" + encodeURIComponent(fetchInfo.startStr)
                    + "&end=" + encodeURIComponent(fetchInfo.endStr);
                
                fetch(url)
                    .then(response => response.json())
                    .then(data => successCallback(data))
                    .catch(error => failureCallback(error));
                
            },

            datesSet:function(info){

                currentView=info.view.type;

            },

            eventClick:function(info){

                openEventModal(info);

            },

            eventDidMount:function(info){

                info.el.style.border="none";
                info.el.style.borderRadius="8px";
                info.el.style.padding="4px 8px";
                info.el.style.fontWeight="600";

            }

        }

    );

    calendar.render();

}

document.addEventListener(

    "DOMContentLoaded",

    function(){

        const tz=document.getElementById("calendarTimezone");

        loadCalendar(tz.value);

        tz.addEventListener(

            "change",

            function(){

                loadCalendar(this.value);

            }

        );

    }

);

</script>
""".formatted(user.getRole());

    }

}