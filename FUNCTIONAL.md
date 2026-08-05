# Council Appeal Auto-Close — What It Does

**Audience:** council officers using the staff intranet page. No technical knowledge needed.

---

## The short version

A customer sends an appeal. It reaches your queue a few minutes later. You reply. If the
customer then goes quiet for 7 days, the appeal closes itself and drops off your active list.

---

## Step by step

### 1. A customer submits an appeal

The customer submits an appeal through the public-facing service — for example, disputing a
parking fine. At that moment it is recorded on the public side only. **You will not see it yet.**

### 2. It arrives in your queue

Every 5 minutes the system sweeps for newly submitted appeals and brings them across to the
staff side. Once collected, the appeal appears in your list with the status **Open**.

The short delay is deliberate: the public record is the source of truth, and the staff
workflow is a separate copy. Nothing is ever lost if one side is briefly unavailable.

### 3. You read it and reply

Open an appeal to see the customer's name, subject, and full message. Type your response and
post it. Two things happen:

- The status changes from **Open** to **Awaiting customer**.
- The date and time of your reply is recorded.

That reply timestamp is what the 7-day clock counts from.

### 4. If the customer goes quiet, it closes itself

Once a day the system reviews every appeal sitting at **Awaiting customer**. Any where your
reply is more than 7 days old is closed automatically:

- Status becomes **Closed**.
- The closing date is recorded.
- The reason is recorded as *"auto-closed: no customer reply"*.

You do nothing. The appeal leaves your active queue and the closure is logged, so there is
always a record of why it closed and when.

---

## What the statuses mean

| Status | Meaning | What's expected of you |
|---|---|---|
| **Open** | Received, nobody has replied yet | Read it and respond |
| **Awaiting customer** | You have replied; waiting on the customer | Nothing — the clock is running |
| **Closed** | Finished, either by you or automatically | Nothing |

An appeal only ever moves forward: Open → Awaiting customer → Closed.

---

## Things worth knowing

**Only appeals you have replied to can auto-close.** An appeal still at **Open** will never be
closed by the system, however long it sits there. If nobody has replied, it stays in the queue
and remains visible. The automation cleans up after your work; it does not do your work.

**Already-closed appeals are left alone.** The closing date and reason recorded the first time
are never overwritten.

**7 days is measured from your reply,** not from when the customer first submitted the appeal.

**Closure is not deletion.** A closed appeal keeps its full history: the original message, your
response, and when and why it closed.

---

## Current limitation, stated plainly

In this version there is **no route for the customer to reply back into the system**, so in
practice every appeal you respond to will auto-close after 7 days. Handling a customer reply —
which would move the appeal back to **Open** and stop the clock — is the obvious next piece of
work, but it is not built yet. Nothing in this build silently pretends otherwise.
