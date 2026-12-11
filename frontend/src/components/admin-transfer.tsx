"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Swal from "sweetalert2";

import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { SiteHeader } from "@/components/site-header";
import {
  cancelTransfer,
  getTransfer,
  markTransferFailed,
  markTransferPaid,
  money,
  when,
  type Transfer,
  type TransferStatus,
} from "@/lib/transfers";

const statusLabel: Record<TransferStatus, string> = {
  PENDING: "Pending",
  PAID: "Paid",
  FAILED: "Failed",
  CANCELLED: "Cancelled",
};

function tell(icon: "success" | "error" | "warning", title: string, text: string) {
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

export function AdminTransfer({ id: rawId }: { id: string }) {
  const id = Number(rawId);
  const [transfer, setTransfer] = useState<Transfer | null>(null);
  const [busy, setBusy] = useState<"pay" | "cancel" | "fail" | null>(null);
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    if (!Number.isInteger(id) || id < 1) {
      setLoaded(true);
      setTransfer(null);
      return;
    }
    let ignore = false;
    getTransfer(id).then(async (result) => {
      if (ignore) {
        return;
      }
      setLoaded(true);
      if (!result.ok) {
        setTransfer(null);
        await tell("error", "Transfer not found", result.message);
        return;
      }
      setTransfer(result.data);
    });
    return () => {
      ignore = true;
    };
  }, [id]);

  async function onPay() {
    if (!transfer) {
      return;
    }
    const confirmed = await Swal.fire({
      icon: "question",
      title: "Mark this transfer as paid?",
      text: `${transfer.customerName} to ${transfer.recipientName}, ${money(transfer.amount)}.`,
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
    setBusy("pay");
    const result = await markTransferPaid(transfer.id);
    setBusy(null);
    if (!result.ok) {
      await tell("error", "Not paid", result.message);
      return;
    }
    setTransfer(result.data);
    await tell("success", "Paid", `${transfer.recipientName} is now paid.`);
  }

  async function onFail() {
    if (!transfer) {
      return;
    }
    const confirmed = await Swal.fire({
      icon: "warning",
      title: "Mark this transfer as failed?",
      text: `${transfer.customerName} to ${transfer.recipientName}, ${money(transfer.amount)}.`,
      showCancelButton: true,
      confirmButtonText: "Mark failed",
      cancelButtonText: "Not yet",
      confirmButtonColor: "#022731",
      cancelButtonColor: "#4d6570",
      background: "#faf8f5",
      color: "#022731",
    });
    if (!confirmed.isConfirmed) {
      return;
    }
    setBusy("fail");
    const result = await markTransferFailed(transfer.id);
    setBusy(null);
    if (!result.ok) {
      await tell("error", "Not failed", result.message);
      return;
    }
    setTransfer(result.data);
    await tell("success", "Failed", `${transfer.recipientName} is now failed.`);
  }

  async function onCancel() {
    if (!transfer) {
      return;
    }
    const confirmed = await Swal.fire({
      icon: "warning",
      title: "Cancel this transfer?",
      text: `${transfer.customerName} to ${transfer.recipientName}, ${money(transfer.amount)}.`,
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
    setBusy("cancel");
    const result = await cancelTransfer(transfer.id);
    setBusy(null);
    if (!result.ok) {
      await tell("error", "Not cancelled", result.message);
      return;
    }
    setTransfer(result.data);
    await tell("success", "Cancelled", `${transfer.recipientName} is now cancelled.`);
  }

  return (
    <div className="mx-auto flex h-dvh max-h-dvh w-full max-w-6xl flex-col gap-4 overflow-hidden px-4 py-4 sm:px-6">
      <SiteHeader />
      <Card className="min-h-0">
        <CardHeader className="pb-0">
          <CardTitle>Transfer {Number.isInteger(id) ? `#${id}` : ""}</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <Link href="/admin" className="text-sm font-medium text-[#022731] underline underline-offset-4">
            All transfers
          </Link>
          {loaded && !transfer ? <p className="text-sm text-[#4d6570]">This transfer is not in the book.</p> : null}
          {transfer ? (
            <>
              <div className="grid gap-3 sm:grid-cols-2">
                <p className="text-sm text-[#4d6570]">
                  Customer
                  <span className="mt-1 block text-base font-medium text-[#022731]">{transfer.customerName}</span>
                </p>
                <p className="text-sm text-[#4d6570]">
                  Recipient
                  <span className="mt-1 block text-base font-medium text-[#022731]">{transfer.recipientName}</span>
                </p>
                <p className="text-sm text-[#4d6570]">
                  Amount
                  <span className="mt-1 block text-base font-medium text-[#022731]">{money(transfer.amount)}</span>
                </p>
                <p className="text-sm text-[#4d6570]">
                  Fee
                  <span className="mt-1 block text-base font-medium text-[#0b7a0b]">{money(transfer.fee)}</span>
                </p>
                <p className="text-sm text-[#4d6570]">
                  Total
                  <span className="mt-1 block text-base font-medium text-[#022731]">{money(transfer.total)}</span>
                </p>
                <p className="text-sm text-[#4d6570]">
                  Sent
                  <span className="mt-1 block text-base font-medium text-[#022731]">{when(transfer.createdAt)}</span>
                </p>
              </div>
              <div className="flex flex-wrap items-center gap-2">
                <Badge variant="outline" className={statusClass(transfer.status)}>
                  {statusLabel[transfer.status]}
                </Badge>
                {transfer.status === "PENDING" ? (
                  <>
                    <Button type="button" disabled={busy !== null} onClick={onPay}>
                      {busy === "pay" ? "Marking paid" : "Mark paid"}
                    </Button>
                    <Button type="button" variant="outline" disabled={busy !== null} onClick={onFail}>
                      {busy === "fail" ? "Marking failed" : "Mark failed"}
                    </Button>
                    <Button type="button" variant="outline" disabled={busy !== null} onClick={onCancel}>
                      {busy === "cancel" ? "Cancelling" : "Cancel"}
                    </Button>
                  </>
                ) : (
                  <p className="text-sm text-[#4d6570]">
                    Only a pending transfer can be marked paid, failed, or cancelled.
                  </p>
                )}
              </div>
            </>
          ) : null}
        </CardContent>
      </Card>
    </div>
  );
}
