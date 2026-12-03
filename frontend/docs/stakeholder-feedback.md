# Stakeholder feedback on the event prototype

The participant tried the student flow for finding an event, checking availability, and registering.

| Backlog item | Feedback | Follow-up |
| --- | --- | --- |
| [B08 · SCRUM-31](https://cbusofteng.atlassian.net/browse/SCRUM-31) | The event and remaining seats were easy to find. The waiting-list option was clear when the event was full. The displayed seats did not change after registering in the prototype. | The list now reads the remaining seats from the backend. The integration check verified that returning to the list after a confirmed registration displays the reduced count. |
| [B13 · SCRUM-36](https://cbusofteng.atlassian.net/browse/SCRUM-36) | The screens were clear. The prototype did not save the registration, and the waiting-list position always displayed 3. | The registration endpoint now creates a server-side entry and returns the confirmed or waitlisted status. The confirmation screen displays that status. The fixed position was removed. The backend currently stores registrations in memory. |
