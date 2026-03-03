Project Overview
This application is a Java-based client-server system designed to manage senior citizen health records and medicine inventory. It utilizes socket programming to allow multiple users to interact with a centralized XML database concurrently.


Sustainable Development Goal (SDG) Alignment
This project is designed to address SDG 3: Good Health and Well-being.

Target 3.8: The system contributes to achieving universal health coverage by providing a structured platform for a barangay to track medicine distribution for senior citizens, ensuring no beneficiary is left behind due to poor record-keeping.

Target 3.b: By digitizing inventory and expiration tracking, the application ensures the availability of essential medicines and prevents the distribution of expired or ineffective drugs to vulnerable populations.

Contribution: The application automates the prescription process, logs patient vitals, and provides real-time stock alerts, which directly improves the efficiency and reliability of community-based healthcare services.

Core Features
Complete CRUD Operations: Users can Create, Read, Update, and Delete both medicine inventory and senior beneficiary records.

Real-time Activity Logging: The server maintains a persistent log of every transaction, including timestamps, the user involved, and specific data affected.

Concurrency Management: The system handles multiple simultaneous client requests using threading and synchronized blocks to prevent data race conditions, such as multiple users prescribing the last unit of a specific medicine.

XML Data Exchange: All communication between the client and server, as well as local data storage, is formatted in XML for maximum portability.