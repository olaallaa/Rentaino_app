package com.retaino.app.data

data class DiscoverDeck(
    val id: String,
    val name: String,
    val description: String,
    val category: String,
    val level: String,
    val colorIndex: Int,
    val cards: List<Pair<String, String>>
)

object DiscoverCatalog {
    val categories = listOf("All", "Languages", "Science", "CS", "Business")

    val decks = listOf(
        DiscoverDeck(
            "spanish", "Spanish Basics", "Everyday Spanish words and phrases.", "Languages", "Beginner", 4,
            listOf(
                "Hola" to "Hello",
                "Gracias" to "Thank you",
                "Por favor" to "Please",
                "Buenos días" to "Good morning",
                "¿Cómo estás?" to "How are you?",
                "Adiós" to "Goodbye",
                "Agua" to "Water",
                "Casa" to "House",
                "Amigo / Amiga" to "Friend",
                "Lo siento" to "I'm sorry"
            )
        ),
        DiscoverDeck(
            "anatomy", "Anatomy Basics", "Core facts about the human body.", "Science", "Beginner", 2,
            listOf(
                "What is the largest organ of the human body?" to "The skin",
                "How many bones does an adult human have?" to "206",
                "Which bone is the longest in the body?" to "The femur",
                "Which bone is the smallest in the body?" to "The stapes (in the middle ear)",
                "What is the functional unit of the kidney?" to "The nephron",
                "Which part of the brain controls balance and coordination?" to "The cerebellum",
                "Where does gas exchange happen in the lungs?" to "In the alveoli",
                "Which muscle separates the chest from the abdomen?" to "The diaphragm",
                "What are the membranes that protect the brain called?" to "The meninges",
                "Which organ pumps blood around the body?" to "The heart"
            )
        ),
        DiscoverDeck(
            "python", "Python Basics", "Syntax and concepts every Pythonista needs.", "CS", "Intermediate", 1,
            listOf(
                "Which keyword defines a function in Python?" to "def",
                "What does len(\"abc\") return?" to "3",
                "Is a tuple mutable or immutable?" to "Immutable",
                "What is the difference between == and is?" to "== compares values, is compares object identity",
                "Which statements handle exceptions?" to "try / except (optionally else and finally)",
                "What does a list comprehension look like?" to "[x + 1 for x in range(5)]",
                "What does self refer to inside a method?" to "The instance the method is called on",
                "Which built-in turns an iterable into a list?" to "list()",
                "How do you start a virtual environment?" to "python -m venv .venv",
                "What does range(3) produce?" to "0, 1, 2"
            )
        ),
        DiscoverDeck(
            "pm", "Project Management", "Key terms and frameworks for managing projects.", "Business", "Intermediate", 3,
            listOf(
                "What does PMBOK stand for?" to "Project Management Body of Knowledge",
                "What is the triple constraint?" to "Scope, time and cost (quality sits in the middle)",
                "What is a milestone?" to "A significant checkpoint or event in a project, with zero duration",
                "What is a Gantt chart?" to "A bar chart showing tasks and their schedule over time",
                "What is the critical path?" to "The longest chain of dependent tasks; it sets the minimum project duration",
                "What is scope creep?" to "Uncontrolled growth of project scope without adjusting time or budget",
                "How long is a typical Agile sprint?" to "1 to 4 weeks",
                "What does RACI stand for?" to "Responsible, Accountable, Consulted, Informed",
                "What is a retrospective for?" to "Reflecting on what went well and what to improve",
                "Who is a stakeholder?" to "Anyone affected by, or able to influence, the project"
            )
        )
    )

    /** Sample deck inserted on first launch so the app is not empty. */
    val sample = DiscoverDeck(
        "sample", "Organic Chemistry", "Functional groups and naming basics.", "Science", "Beginner", 0,
        listOf(
            "What is the functional group of <b>alcohols</b>?" to "-OH (hydroxyl group)\nSuffix: <i>-ol</i>, e.g. ethanol",
            "What is the functional group of <b>carboxylic acids</b>?" to "-COOH (carboxyl group)\nSuffix: <i>-oic acid</i>",
            "What is the functional group of <b>aldehydes</b>?" to "-CHO at the end of a carbon chain\nSuffix: <i>-al</i>",
            "What is the functional group of <b>ketones</b>?" to "C=O inside the carbon chain\nSuffix: <i>-one</i>",
            "What is the general structure of an <b>ether</b>?" to "R-O-R'",
            "What is the functional group of <b>amines</b>?" to "-NH2 (or substituted nitrogen)\nSuffix: <i>-amine</i>"
        )
    )
}
