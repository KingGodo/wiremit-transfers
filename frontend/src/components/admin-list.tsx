"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import Swal from "sweetalert2";

import { Badge } from "@/components/ui/badge";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { SiteHeader } from "@/components/site-header";
import { listAllTransfers, money, when, type Transfer, type TransferStatus } from "@/lib/transfers";

const statusLabel: Record<TransferStatus, string> = {
  PENDING: "Pending",
  PAID: "Paid",
  FAILED: "Failed",
  CANCELLED: "Cancelled",
};

function tell(title: string, text: string) {
  return Swal.fire({
    icon: "error",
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

export function AdminList() {
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [loaded, setLoaded] = useState(false);

  useEffect(() => {
    let ignore = false;
    listAllTransfers().then(async (result) => {
      if (ignore) {
        return;
      }
      setLoaded(true);
      if (!result.ok) {
        setTransfers([]);
        await tell("Could not load transfers", result.message);
        return;
      }
      setTransfers(result.data);
    });
    return () => {
      ignore = true;
    };
  }, []);

  return (
    <div className="mx-auto flex h-dvh max-h-dvh w-full max-w-6xl flex-col gap-4 overflow-hidden px-4 py-4 sm:px-6">
      <SiteHeader />
      <Card className="flex min-h-0 flex-1 flex-col">
        <CardHeader className="pb-0">
          <CardTitle>All transfers</CardTitle>
        </CardHeader>
        <CardContent className="min-h-0 flex-1 overflow-y-auto">
          {loaded && transfers.length === 0 ? (
            <p className="text-sm text-[#4d6570]">No transfers yet.</p>
          ) : null}
          <ul className="flex flex-col gap-2">
            {transfers.map((transfer) => (
              <li key={transfer.id}>
                <Link
                  href={`/admin/${transfer.id}`}
                  className="grid gap-2 rounded-lg border border-[#022731]/10 px-3 py-2.5 transition-colors hover:bg-[#e7f8e7] sm:grid-cols-[1fr_auto] sm:items-center"
                >
                  <div className="min-w-0">
                    <p className="truncate font-medium text-[#022731]">
                      {transfer.customerName}
                      <span className="mx-1.5 font-normal text-[#4d6570]">to</span>
                      {transfer.recipientName}
                      <span className="ml-2 font-normal text-[#4d6570]">#{transfer.id}</span>
                    </p>
                    <p className="truncate text-sm text-[#4d6570]">
                      {money(transfer.amount)} · fee {money(transfer.fee)} · {money(transfer.total)} ·{" "}
                      {when(transfer.createdAt)}
                    </p>
                  </div>
                  <Badge variant="outline" className={statusClass(transfer.status)}>
                    {statusLabel[transfer.status]}
                  </Badge>
                </Link>
              </li>
            ))}
          </ul>
        </CardContent>
      </Card>
    </div>
  );
}
