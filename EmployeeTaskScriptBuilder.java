package com.roaster;

public class EmployeeTaskScriptBuilder {

    public EmployeeTaskScriptBuilder() {
    }

    public static String build() {

        return """
<script>

document.addEventListener("DOMContentLoaded", function(){

    const search =
        document.querySelector("input[type='text']");

    const status =
        document.querySelector("select");

    if(!search || !status){
        return;
    }

    const cards =
        document.querySelectorAll(".task-card");

    function filterTasks(){

        const query =
            search.value.trim().toLowerCase();

        const selected =
            status.value.toLowerCase();

        cards.forEach(function(card){

            const text =
                card.textContent.toLowerCase();

            const state =
                (card.dataset.status || "")
                    .toLowerCase();

            const searchMatch =
                text.includes(query);

            const statusMatch =
                selected === "all"
                ||
                state === selected;

            card.style.display =
                searchMatch && statusMatch
                ? ""
                : "none";

        });

    }

    search.addEventListener(
        "input",
        filterTasks
    );

    status.addEventListener(
        "change",
        filterTasks
    );

});

</script>
""";

    }

}