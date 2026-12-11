"use client";

import { useEffect, useMemo, useRef, useState, type FormEvent } from "react";
import Swal from "sweetalert2";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from "@/components/ui/select";
import { SiteHeader } from "@/components/site-header";
import { customers } from "@/lib/sample";
import {
  cancelTransfer,
  markTransferPaid,
  checkHealth,
  createTransfer,
  listTransfers,
  money,
  previewFee,
  when,
  type Transfer,
  type TransferStatus,
} from "@/lib/transfers";

import "sweetalert2/dist/sweetalert2.min.css";

const statuses: Array<TransferStatus | "ALL"> = ["ALL", "PENDING", "PAID", "FAILED", "CANCELLED"];

const statusLabel: Record<TransferStatus, string> = {
  PENDING: "Pending",
  PAID: "Paid",
  FAILED: "Failed",
  CANCELLED: "Cancelled",
};

function tell(icon: "success" | "error" | "warning" | "info" | "question", title: string, text: string) {
  return Swal.fire({
    icon,
    title,
    text,
    confirmButtonText: "OK",
    confirmButtonColor: "#022731",
    background: "#faf8f5",
    color: "#022731",
  });
}

function statusClass(status: TransferStatus) {
  if (status === "PENDING") {
    return "border-[#17cf17]/40 bg-[#17cf17]/15 text-[#022731]";
  }
  if (status === "PAID") {
    return "bg-[#022731] text-[#faf8f5]";
  }
  if (status === "FAILED") {
    return "bg-destructive/10 text-destructive";
  }
  return "border-[#022731]/15 bg-transparent text-[#4d6570]";
}

export function TransferDesk() {
  const [customerId, setCustomerId] = useState("1");
  const [recipientId, setRecipientId] = useState("1");
  const [amount, setAmount] = useState("100.00");
  const [status, setStatus] = useState<TransferStatus | "ALL">("ALL");
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [sending, setSending] = useState(false);
  const [cancellingId, setCancellingId] = useState<number | null>(null);
  const [payingId, setPayingId] = useState<number | null>(null);
  const [apiUp, setApiUp] = useState<boolean | null>(null);
  const [listLoaded, setListLoaded] = useState(false);
  const sendAttempt = useRef<{ key: string; fingerprint: string } | null>(null);

  const customer = customers.find((item) => String(item.id) === customerId) ?? customers[0];
  const recipient = customer.recipients.find((item) => String(item.id) === recipientId);
  const parsedAmount = Number(amount);
  const amountReady = Number.isFinite(parsedAmount) && parsedAmount >= 10 && parsedAmount <= 1000;
  const feePreview = amountReady ? previewFee(parsedAmount) : null;

  const load = useMemo(() => {
    return async (nextCustomerId: string, nextStatus: TransferStatus | "ALL") => {
      const result = await listTransfers(Number(nextCustomerId), nextStatus === "ALL" ? "" : nextStatus);
      setListLoaded(true);
      if (!result.ok) {
        setTransfers([]);
        await tell("error", "Could not load transfers", result.message);
        return;
      }
      setTransfers(result.data);
    };
  }, []);

  useEffect(() => {
    let ignore = false;
    checkHealth().then((result) => {
      if (ignore) {
        return;
      }
      const up = result.ok && result.data.status === "ok";
      setApiUp(up);
      if (!up) {
        void tell("warning", "API is down", "Start the API with docker compose, then refresh this page.");
      }
    });
    return () => {
      ignore = true;
    };
  }, []);

  useEffect(() => {
    void load(customerId, status);
  }, [customerId, status, load]);

  function onCustomerChange(value: string | null) {
    if (!value) {
      return;
    }
    const next = customers.find((item) => String(item.id) === value);
    setCustomerId(value);
    setRecipientId(String(next?.recipients[0]?.id ?? ""));
  }

  async function onSubmit(event: FormEvent) {
    event.preventDefault();
    if (!Number.isFinite(parsedAmount)) {
      await tell("error", "Check the amount", "Enter a number between 10.00 and 1000.00.");
      return;
    }

    const confirmed = await Swal.fire({
      icon: "question",
      title: "Send this transfer?",
      text: feePreview
        ? `${customer.name} to ${recipient?.name}. ${money(parsedAmount)}, fee ${money(feePreview)}, total ${money(parsedAmount + feePreview)}.`
        : `${customer.name} to ${recipient?.name}. Amount ${amount}.`,
      showCancelButton: true,
      confirmButtonText: "Send",
      cancelButtonText: "Back",
      confirmButtonColor: "#022731",
      cancelButtonColor: "#4d6570",
      background: "#faf8f5",
      color: "#022731",
    });
    if (!confirmed.isConfirmed) {
      return;
    }

    const body = {
      customerId: Number(customerId),
      recipientId: Number(recipientId),
      amount: parsedAmount,
    };
    const fingerprint = JSON.stringify(body);
    if (!sendAttempt.current || sendAttempt.current.fingerprint !== fingerprint) {
      sendAttempt.current = { key: crypto.randomUUID(), fingerprint };
    }

    setSending(true);
    const result = await createTransfer(body, sendAttempt.current.key);
    setSending(false);
    if (!result.ok) {
      await tell("error", "Not sent", result.message);
      return;
    }
    sendAttempt.current = null;
    await tell(
      "success",
      "Sent",
      `Fee ${money(result.data.fee)}, total ${money(result.data.total)}. Status is pending.`,
    );
    setStatus("ALL");
    await load(customerId, "ALL");
  }

  async function onCancel(transfer: Transfer) {
    const confirmed = await Swal.fire({
      icon: "warning",
      title: "Cancel this transfer?",
      text: `${transfer.recipientName}, ${money(transfer.amount)}. Only a pending transfer can be cancelled.`,
      showCancelButton: true,
      confirmButtonText: "Cancel transfer",
      cancelButtonText: "Keep it",
      confirmButtonColor: "#022731",
      cancelButtonColor: "#4d6570",
      background: "#faf8f5",
      color: "#022731",
    });
    if (!confirmed.isConfirmed) {
      return;
    }

    setCancellingId(transfer.id);
    const result = await cancelTransfer(transfer.id);
    setCancellingId(null);
    if (!result.ok) {
      await tell("error", "Not cancelled", result.message);
      return;
    }
    await tell("success", "Cancelled", `${transfer.recipientName} is now cancelled.`);
    await load(customerId, status);
  }

  async function onPay(transfer: Transfer) {
    const confirmed = await Swal.fire({
      icon: "question",
      title: "Mark this transfer as paid?",
      text: `${transfer.recipientName}, ${money(transfer.amount)}. Only a pending transfer can be marked paid.`,
      showCancelButton: true,
      confirmButtonText: "Mark paid",
      cancelButtonText: "Not yet",
      confirmButtonColor: "#022731",
      cancelButtonColor: "#4d6570",
      background: "#faf8f5",
      color: "#022731",
    });
    if (!confirmed.isConfirmed) {
      return;
    }

    setPayingId(transfer.id);
    const result = await markTransferPaid(transfer.id);
    setPayingId(null);
    if (!result.ok) {
      await tell("error", "Not paid", result.message);
      return;
    }
    await tell("success", "Paid", `${transfer.recipientName} is now paid.`);
    await load(customerId, status);
  }

  return (
    <div className="mx-auto flex h-dvh max-h-dvh w-full max-w-6xl flex-col gap-4 overflow-hidden px-4 py-4 sm:px-6">
      <SiteHeader>
        <p className="text-sm font-medium text-[#022731]">
          <span
            className={`mr-2 inline-block size-2 rounded-full ${apiUp ? "bg-[#17cf17]" : "bg-[#4d6570]"}`}
            aria-hidden
          />
          {apiUp === null ? "Checking the API" : apiUp ? "API is up" : "API is down"}
        </p>
      </SiteHeader>

      <div className="grid min-h-0 flex-1 items-stretch gap-4 lg:grid-cols-[20rem_1fr]">
        <Card className="min-h-0">
          <CardHeader className="pb-0">
            <CardTitle>New transfer</CardTitle>
          </CardHeader>
          <CardContent>
            <form className="flex flex-col gap-3" onSubmit={onSubmit}>
              <div className="flex flex-col gap-1.5">
                <Label htmlFor="customer">Customer</Label>
                <Select
                  value={customerId}
                  onValueChange={onCustomerChange}
                  items={customers.map((item) => ({ value: String(item.id), label: item.name }))}
                >
                  <SelectTrigger id="customer" className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {customers.map((item) => (
                      <SelectItem key={item.id} value={String(item.id)}>
                        {item.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="flex flex-col gap-1.5">
                <Label htmlFor="recipient">Recipient</Label>
                <Select
                  value={recipientId}
                  onValueChange={(value) => {
                    if (value) {
                      setRecipientId(value);
                    }
                  }}
                  items={customer.recipients.map((item) => ({ value: String(item.id), label: item.name }))}
                >
                  <SelectTrigger id="recipient" className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {customer.recipients.map((item) => (
                      <SelectItem key={item.id} value={String(item.id)}>
                        {item.name}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              </div>

              <div className="flex flex-col gap-1.5">
                <Label htmlFor="amount">Amount</Label>
                <Input
                  id="amount"
                  inputMode="decimal"
                  value={amount}
                  onChange={(event) => setAmount(event.target.value)}
                  className="h-10"
                />
              </div>

              <p className="text-sm text-[#4d6570]">
                {feePreview === null ? (
                  "Amount must be between 10.00 and 1000.00."
                ) : (
                  <>
                    Fee <span className="font-semibold text-[#0b7a0b]">{money(feePreview)}</span>
                    {" · "}
                    Total {money(parsedAmount + feePreview)}
                  </>
                )}
              </p>

              <Button type="submit" size="lg" className="h-10" disabled={sending}>
                {sending ? "Sending" : "Send"}
              </Button>
            </form>
          </CardContent>
        </Card>

        <Card className="flex min-h-0 flex-col">
          <CardHeader className="flex flex-row items-center justify-between gap-3 pb-0">
            <CardTitle>{customer.name}</CardTitle>
            <Select
              value={status}
              onValueChange={(value) => {
                if (value) {
                  setStatus(value as TransferStatus | "ALL");
                }
              }}
              items={statuses.map((item) => ({
                value: item,
                label: item === "ALL" ? "All" : statusLabel[item],
              }))}
            >
              <SelectTrigger className="w-36" aria-label="Status">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {statuses.map((item) => (
                  <SelectItem key={item} value={item}>
                    {item === "ALL" ? "All" : statusLabel[item]}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
          </CardHeader>
          <CardContent className="min-h-0 flex-1 overflow-y-auto">
            {listLoaded && transfers.length === 0 ? (
              <p className="text-sm text-[#4d6570]">{customer.name} has not sent a transfer in this list.</p>
            ) : null}
            <ul className="flex flex-col gap-2">
              {transfers.map((transfer) => (
                <li
                  key={transfer.id}
                  className="grid gap-2 rounded-lg border border-[#022731]/10 px-3 py-2.5 sm:grid-cols-[1fr_auto] sm:items-center"
                >
                  <div className="min-w-0">
                    <p className="truncate font-medium text-[#022731]">
                      {transfer.recipientName}
                      <span className="ml-2 font-normal text-[#4d6570]">#{transfer.id}</span>
                    </p>
                    <p className="truncate text-sm text-[#4d6570]">
                      {money(transfer.amount)} · fee {money(transfer.fee)} · {money(transfer.total)} ·{" "}
                      {when(transfer.createdAt)}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <Badge variant="outline" className={statusClass(transfer.status)}>
                      {statusLabel[transfer.status]}
                    </Badge>
                    {transfer.status === "PENDING" ? (
                      <>
                        <Button
                          type="button"
                          size="sm"
                          disabled={payingId === transfer.id || cancellingId === transfer.id}
                          onClick={() => onPay(transfer)}
                        >
                          Mark paid
                        </Button>
                        <Button
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={payingId === transfer.id || cancellingId === transfer.id}
                          onClick={() => onCancel(transfer)}
                        >
                          Cancel
                        </Button>
                      </>
                    ) : null}
                  </div>
                </li>
              ))}
            </ul>
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
