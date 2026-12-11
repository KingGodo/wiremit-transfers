export type RecipientOption = {
  id: number;
  name: string;
};

export type CustomerOption = {
  id: number;
  name: string;
  recipients: RecipientOption[];
};

export const customers: CustomerOption[] = [
  {
    id: 1,
    name: "Tariro Moyo",
    recipients: [
      { id: 1, name: "Amina Hassan" },
      { id: 2, name: "John Banda" },
    ],
  },
  {
    id: 2,
    name: "Blessing Ncube",
    recipients: [{ id: 3, name: "Grace Phiri" }],
  },
  {
    id: 3,
    name: "Chiedza Dube",
    recipients: [{ id: 4, name: "Peter Okonkwo" }],
  },
];
